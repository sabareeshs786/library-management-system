package com.library;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.model.PatronType;
import com.library.notification.EmailNotificationObserver;
import com.library.notification.InAppNotificationObserver;
import com.library.recommendation.CollaborativeRecommendationStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/** Walk-through of every feature. Run with {@code mvn compile exec:java}. */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        Library library = new Library();
        InAppNotificationObserver inApp = new InAppNotificationObserver();
        library.notifications().subscribe(new EmailNotificationObserver());
        library.notifications().subscribe(inApp);

        section("Branches and books");
        library.branches().addBranch(new Branch("DT", "Downtown", "1 Main St"));
        library.branches().addBranch(new Branch("UP", "Uptown", "99 Hill Rd"));

        library.books().addBook(new Book("978-0134685991", "Effective Java", "Joshua Bloch", 2018, "Programming"));
        library.books().addBook(new Book("978-0201633610", "Design Patterns", "Erich Gamma", 1994, "Programming"));
        library.books().addBook(new Book("978-0132350884", "Clean Code", "Robert C. Martin", 2008, "Programming"));
        library.books().addBook(new Book("978-0547928227", "The Hobbit", "J.R.R. Tolkien", 1937, "Fantasy"));
        library.books().addBook(new Book("978-0618640157", "The Lord of the Rings", "J.R.R. Tolkien", 1954, "Fantasy"));
        library.books().addBook(new Book("978-0553293357", "Foundation", "Isaac Asimov", 1951, "Science Fiction"));

        library.inventory().addCopies("9780134685991", "DT", 1);
        library.inventory().addCopies("9780201633610", "DT", 2);
        library.inventory().addCopies("9780132350884", "DT", 1);
        library.inventory().addCopies("9780547928227", "DT", 1);
        library.inventory().addCopies("9780618640157", "UP", 1);
        library.inventory().addCopies("9780553293357", "UP", 2);

        library.books().updateBook("9780132350884", "Clean Code: A Handbook of Agile Software Craftsmanship",
                null, null, null);

        section("Search");
        print("Title 'clean'", library.books().searchByTitle("clean"));
        print("Author 'tolkien'", library.books().searchByAuthor("tolkien"));
        print("ISBN 978-0-553-29335-7", library.books().searchByIsbn("978-0-553-29335-7"));

        section("Patrons");
        Patron alice = library.patrons().registerPatron(PatronType.STUDENT, "Alice", "alice@example.com");
        Patron bob = library.patrons().registerPatron(PatronType.FACULTY, "Bob", "bob@example.com");
        Patron carol = library.patrons().registerPatron(PatronType.GENERAL, "Carol", "carol@example.com");
        library.patrons().updatePatron(carol.getId(), "Carol Smith", null);
        library.patrons().addPreferredGenre(alice.getId(), "Fantasy");

        section("Lending");
        LendingRecord aliceLoan = library.lending().checkout(alice.getId(), "9780134685991", "DT");
        library.lending().checkout(bob.getId(), "9780201633610", "DT");
        library.lending().checkout(bob.getId(), "9780132350884", "DT");
        library.lending().checkout(carol.getId(), "9780201633610", "DT");
        try {
            library.lending().checkout(carol.getId(), "9780134685991", "DT");
        } catch (LibraryException e) {
            log.info("Expected failure: {}", e.getMessage());
        }

        section("Reservations and notifications");
        library.reservations().reserve(carol.getId(), "9780134685991", "DT");
        library.lending().returnBook(aliceLoan.getCopyId());
        try {
            library.lending().checkout(bob.getId(), "9780134685991", "DT");
        } catch (LibraryException e) {
            log.info("Expected failure (copy is on hold for Carol): {}", e.getMessage());
        }
        library.lending().checkout(carol.getId(), "9780134685991", "DT");
        log.info("Carol's in-app inbox: {}", inApp.getInbox(carol.getId()).size() + " message(s)");

        section("Inventory");
        log.info("Downtown summary: {}", library.inventory().getBranchSummary("DT"));
        log.info("Uptown summary:   {}", library.inventory().getBranchSummary("UP"));
        log.info("Borrowed copies:  {}", library.inventory().getBorrowedCopies());

        section("Branch transfer");
        BookCopy foundation = library.inventory().getAvailableCopies("9780553293357", "UP").get(0);
        library.branches().transferCopy(foundation.getCopyId(), "DT");
        library.lending().checkout(alice.getId(), "9780553293357", "DT");
        log.info("Uptown summary after transfer: {}", library.inventory().getBranchSummary("UP"));

        section("Borrowing history");
        library.patrons().getBorrowingHistory(alice.getId()).forEach(r -> log.info("Alice: {}", r));

        section("Recommendations");
        print("Preference-based for Alice", library.recommendations().recommend(alice.getId(), 3));
        library.recommendations().setStrategy(new CollaborativeRecommendationStrategy(
                library.bookRepository(), library.patronRepository()));
        print("Collaborative for Carol", library.recommendations().recommend(carol.getId(), 3));
    }

    private static void section(String title) {
        log.info("========== {} ==========", title);
    }

    private static void print(String label, List<Book> books) {
        log.info("{}:", label);
        books.forEach(b -> log.info("   - {}", b));
    }
}
