package com.library.service;

import com.library.exception.BookNotAvailableException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.EntityNotFoundException;
import com.library.exception.InvalidOperationException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.CopyStatus;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.repository.Repository;
import com.library.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** Checkout and return of books. Publishes {@link LendingEventListener} events. */
public class LendingService {

    private static final Logger log = LoggerFactory.getLogger(LendingService.class);

    private final Repository<BookCopy, String> copyRepository;
    private final Repository<LendingRecord, String> lendingRepository;
    private final BookService bookService;
    private final PatronService patronService;
    private final BranchService branchService;
    private final Clock clock;
    private final IdGenerator lendingIds = new IdGenerator("L");
    private final List<LendingEventListener> listeners = new CopyOnWriteArrayList<>();

    public LendingService(Repository<BookCopy, String> copyRepository,
                          Repository<LendingRecord, String> lendingRepository,
                          BookService bookService, PatronService patronService,
                          BranchService branchService, Clock clock) {
        this.copyRepository = Objects.requireNonNull(copyRepository);
        this.lendingRepository = Objects.requireNonNull(lendingRepository);
        this.bookService = Objects.requireNonNull(bookService);
        this.patronService = Objects.requireNonNull(patronService);
        this.branchService = Objects.requireNonNull(branchService);
        this.clock = Objects.requireNonNull(clock);
    }

    public void addListener(LendingEventListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    /**
     * Checks out a copy of the book at the given branch. A copy on hold for this patron
     * (from a reservation) is preferred over a generally available copy.
     */
    public synchronized LendingRecord checkout(String patronId, String isbn, String branchId) {
        Patron patron = patronService.getPatron(patronId);
        Book book = bookService.getBook(isbn);
        branchService.getBranch(branchId);

        if (!patron.canBorrow()) {
            log.warn("Checkout refused: patron {} at borrow limit {}", patronId, patron.getMaxBorrowLimit());
            throw new BorrowLimitExceededException(patronId, patron.getMaxBorrowLimit());
        }

        BookCopy copy = copyRepository
                .findWhere(c -> c.getIsbn().equals(book.getIsbn())
                        && c.getBranchId().equals(branchId)
                        && c.isBorrowableBy(patronId))
                .stream()
                .min(Comparator.comparing((BookCopy c) -> c.getStatus() != CopyStatus.ON_HOLD)
                        .thenComparing(BookCopy::getCopyId))
                .orElseThrow(() -> {
                    log.warn("Checkout refused: no copy of {} available at {}", book.getIsbn(), branchId);
                    return new BookNotAvailableException(book.getIsbn(), branchId);
                });

        copy.checkOut(patronId);
        LocalDate today = LocalDate.now(clock);
        LendingRecord record = new LendingRecord(lendingIds.next(), copy.getCopyId(), book.getIsbn(), patronId,
                branchId, today, today.plusDays(patron.getLoanPeriodDays()));
        lendingRepository.save(record);
        patron.addLendingRecord(record);
        log.info("Patron {} checked out {} ({}), due {}", patronId, book.getTitle(), copy.getCopyId(), record.getDueDate());

        listeners.forEach(l -> l.onCheckout(record, copy));
        return record;
    }

    public synchronized LendingRecord returnBook(String copyId) {
        BookCopy copy = copyRepository.findById(copyId)
                .orElseThrow(() -> new EntityNotFoundException("Copy", copyId));
        LendingRecord record = lendingRepository.findWhere(r -> r.getCopyId().equals(copyId) && r.isActive())
                .stream().findFirst()
                .orElseThrow(() -> new InvalidOperationException("Copy " + copyId + " is not currently borrowed"));

        LocalDate today = LocalDate.now(clock);
        record.markReturned(today);
        copy.checkIn();
        if (record.isOverdue(today)) {
            log.warn("Copy {} returned late by patron {} (due {}, returned {})",
                    copyId, record.getPatronId(), record.getDueDate(), today);
        }
        log.info("Copy {} returned by patron {}", copyId, record.getPatronId());

        listeners.forEach(l -> l.onReturn(record, copy));
        return record;
    }

    public List<LendingRecord> getActiveLoans() {
        return lendingRepository.findWhere(LendingRecord::isActive);
    }

    public List<LendingRecord> getOverdueLoans() {
        LocalDate today = LocalDate.now(clock);
        return lendingRepository.findWhere(r -> r.isActive() && r.isOverdue(today));
    }
}
