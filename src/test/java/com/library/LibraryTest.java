package com.library;

import com.library.exception.BookNotAvailableException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.InvalidOperationException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.CopyStatus;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.model.PatronType;
import com.library.model.Reservation;
import com.library.notification.InAppNotificationObserver;
import com.library.notification.Notification;
import com.library.recommendation.CollaborativeRecommendationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LibraryTest {

    private static final String JAVA = "9780134685991";
    private static final String HOBBIT = "9780547928227";
    private static final String LOTR = "9780618640157";

    private Library library;
    private InAppNotificationObserver inbox;

    @BeforeEach
    void setUp() {
        library = new Library(Clock.fixed(Instant.parse("2026-01-10T10:00:00Z"), ZoneOffset.UTC));
        inbox = new InAppNotificationObserver();
        library.notifications().subscribe(inbox);
        library.branches().addBranch(new Branch("DT", "Downtown", "1 Main St"));
        library.branches().addBranch(new Branch("UP", "Uptown", "2 Hill Rd"));
        library.books().addBook(new Book("978-0134685991", "Effective Java", "Joshua Bloch", 2018, "Programming"));
        library.books().addBook(new Book(HOBBIT, "The Hobbit", "J.R.R. Tolkien", 1937, "Fantasy"));
        library.books().addBook(new Book(LOTR, "The Lord of the Rings", "J.R.R. Tolkien", 1954, "Fantasy"));
        library.inventory().addCopies(JAVA, "DT", 1);
        library.inventory().addCopies(HOBBIT, "DT", 2);
        library.inventory().addCopies(LOTR, "DT", 1);
    }

    private Patron student(String name) {
        return library.patrons().registerPatron(PatronType.STUDENT, name, name.toLowerCase() + "@x.com");
    }

    @Test
    void searchByTitleAuthorAndIsbn() {
        assertEquals(1, library.books().searchByTitle("effective").size());
        assertEquals(2, library.books().searchByAuthor("TOLKIEN").size());
        assertEquals("Effective Java", library.books().searchByIsbn("978-0-13-468599-1").get(0).getTitle());
    }

    @Test
    void addDuplicateBookFails() {
        assertThrows(InvalidOperationException.class,
                () -> library.books().addBook(new Book(JAVA, "X", "Y", 2000, "Z")));
    }

    @Test
    void updateAndRemoveBook() {
        library.books().updateBook(JAVA, "Effective Java 3rd Ed", null, null, null);
        assertEquals("Effective Java 3rd Ed", library.books().getBook(JAVA).getTitle());
        library.books().removeBook(JAVA);
        assertTrue(library.books().searchByIsbn(JAVA).isEmpty());
        assertTrue(library.inventory().getCopies(JAVA, "DT").isEmpty());
    }

    @Test
    void cannotRemoveBookWhileBorrowed() {
        library.lending().checkout(student("Ann").getId(), JAVA, "DT");
        assertThrows(InvalidOperationException.class, () -> library.books().removeBook(JAVA));
    }

    @Test
    void checkoutAndReturnUpdateInventoryAndHistory() {
        Patron ann = student("Ann");
        LendingRecord record = library.lending().checkout(ann.getId(), JAVA, "DT");
        assertEquals(record.getCheckoutDate().plusDays(14), record.getDueDate());
        assertFalse(library.inventory().isAvailable(JAVA, "DT"));
        assertEquals(1, library.inventory().getBorrowedCopies().size());

        library.lending().returnBook(record.getCopyId());
        assertTrue(library.inventory().isAvailable(JAVA, "DT"));
        List<LendingRecord> history = library.patrons().getBorrowingHistory(ann.getId());
        assertEquals(1, history.size());
        assertFalse(history.get(0).isActive());
    }

    @Test
    void checkoutUnavailableBookFails() {
        library.lending().checkout(student("Ann").getId(), JAVA, "DT");
        assertThrows(BookNotAvailableException.class,
                () -> library.lending().checkout(student("Ben").getId(), JAVA, "DT"));
    }

    @Test
    void borrowLimitEnforcedPerPatronType() {
        Patron ann = student("Ann");
        library.lending().checkout(ann.getId(), JAVA, "DT");
        library.lending().checkout(ann.getId(), HOBBIT, "DT");
        library.lending().checkout(ann.getId(), LOTR, "DT");
        assertThrows(BorrowLimitExceededException.class,
                () -> library.lending().checkout(ann.getId(), HOBBIT, "DT"));
    }

    @Test
    void returningCopyThatIsNotBorrowedFails() {
        String copyId = library.inventory().getCopies(JAVA, "DT").get(0).getCopyId();
        assertThrows(InvalidOperationException.class, () -> library.lending().returnBook(copyId));
    }

    @Test
    void reservationHoldsReturnedCopyAndNotifiesPatron() {
        Patron ann = student("Ann");
        Patron ben = student("Ben");
        Patron cat = student("Cat");
        LendingRecord loan = library.lending().checkout(ann.getId(), JAVA, "DT");
        Reservation reservation = library.reservations().reserve(ben.getId(), JAVA, "DT");

        library.lending().returnBook(loan.getCopyId());

        assertEquals(Reservation.Status.READY_FOR_PICKUP, reservation.getStatus());
        assertEquals(CopyStatus.ON_HOLD, library.inventory().getCopy(loan.getCopyId()).getStatus());
        List<Notification> messages = inbox.getInbox(ben.getId());
        assertEquals(1, messages.size());
        assertEquals(Notification.NotificationType.RESERVATION_READY, messages.get(0).type());

        assertThrows(BookNotAvailableException.class, () -> library.lending().checkout(cat.getId(), JAVA, "DT"));
        library.lending().checkout(ben.getId(), JAVA, "DT");
        assertEquals(Reservation.Status.FULFILLED, reservation.getStatus());
    }

    @Test
    void cancellingReadyReservationPassesCopyToNextInLine() {
        Patron ann = student("Ann");
        Patron ben = student("Ben");
        Patron cat = student("Cat");
        LendingRecord loan = library.lending().checkout(ann.getId(), JAVA, "DT");
        Reservation first = library.reservations().reserve(ben.getId(), JAVA, "DT");
        Reservation second = library.reservations().reserve(cat.getId(), JAVA, "DT");
        library.lending().returnBook(loan.getCopyId());

        library.reservations().cancel(first.getId());

        assertEquals(Reservation.Status.CANCELLED, first.getStatus());
        assertEquals(Reservation.Status.READY_FOR_PICKUP, second.getStatus());
        assertEquals(1, inbox.getInbox(cat.getId()).size());
    }

    @Test
    void cannotReserveAvailableBook() {
        assertThrows(InvalidOperationException.class,
                () -> library.reservations().reserve(student("Ann").getId(), JAVA, "DT"));
    }

    @Test
    void transferMovesAvailableCopyBetweenBranches() {
        BookCopy copy = library.inventory().getCopies(JAVA, "DT").get(0);
        library.branches().transferCopy(copy.getCopyId(), "UP");
        assertTrue(library.inventory().isAvailable(JAVA, "UP"));
        assertFalse(library.inventory().isAvailable(JAVA, "DT"));
    }

    @Test
    void cannotTransferBorrowedCopy() {
        LendingRecord loan = library.lending().checkout(student("Ann").getId(), JAVA, "DT");
        assertThrows(InvalidOperationException.class,
                () -> library.branches().transferCopy(loan.getCopyId(), "UP"));
    }

    @Test
    void preferenceRecommendationsFavourGenreAndExcludeReadBooks() {
        Patron ann = student("Ann");
        library.patrons().addPreferredGenre(ann.getId(), "fantasy");
        library.lending().checkout(ann.getId(), HOBBIT, "DT");

        List<Book> recs = library.recommendations().recommend(ann.getId(), 5);
        assertEquals(LOTR, recs.get(0).getIsbn());
        assertTrue(recs.stream().noneMatch(b -> b.getIsbn().equals(HOBBIT)));
    }

    @Test
    void collaborativeRecommendationsUseSimilarPatrons() {
        Patron ann = student("Ann");
        Patron ben = student("Ben");
        library.lending().checkout(ann.getId(), HOBBIT, "DT");
        library.lending().checkout(ann.getId(), LOTR, "DT");
        library.lending().checkout(ben.getId(), HOBBIT, "DT");
        library.recommendations().setStrategy(
                new CollaborativeRecommendationStrategy(library.bookRepository(), library.patronRepository()));

        List<Book> recs = library.recommendations().recommend(ben.getId(), 3);
        assertEquals(List.of(LOTR), recs.stream().map(Book::getIsbn).toList());
    }

    @Test
    void patronUpdateAndDuplicateEmail() {
        Patron ann = student("Ann");
        library.patrons().updatePatron(ann.getId(), "Ann Lee", "ann.lee@x.com");
        assertEquals("Ann Lee", library.patrons().getPatron(ann.getId()).getName());
        assertThrows(InvalidOperationException.class,
                () -> library.patrons().registerPatron(PatronType.GENERAL, "Other", "ann.lee@x.com"));
        assertThrows(IllegalArgumentException.class,
                () -> library.patrons().updatePatron(ann.getId(), null, "not-an-email"));
    }
}
