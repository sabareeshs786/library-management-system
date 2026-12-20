package com.library.service;

import com.library.exception.EntityNotFoundException;
import com.library.exception.InvalidOperationException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.model.Reservation;
import com.library.notification.Notification.NotificationType;
import com.library.notification.NotificationService;
import com.library.repository.Repository;
import com.library.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reservation queue per (book, branch). Listens to lending events: when a copy is returned,
 * it is held for the next patron in line and that patron is notified.
 */
public class ReservationService implements LendingEventListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final Repository<Reservation, String> reservationRepository;
    private final Repository<BookCopy, String> copyRepository;
    private final BookService bookService;
    private final PatronService patronService;
    private final BranchService branchService;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;
    private final Clock clock;
    private final IdGenerator reservationIds = new IdGenerator("R");
    /** FIFO queues of pending reservations keyed by isbn|branch. */
    private final Map<String, Deque<Reservation>> queues = new HashMap<>();

    public ReservationService(Repository<Reservation, String> reservationRepository,
                              Repository<BookCopy, String> copyRepository,
                              BookService bookService, PatronService patronService,
                              BranchService branchService, InventoryService inventoryService,
                              NotificationService notificationService, Clock clock) {
        this.reservationRepository = Objects.requireNonNull(reservationRepository);
        this.copyRepository = Objects.requireNonNull(copyRepository);
        this.bookService = Objects.requireNonNull(bookService);
        this.patronService = Objects.requireNonNull(patronService);
        this.branchService = Objects.requireNonNull(branchService);
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.notificationService = Objects.requireNonNull(notificationService);
        this.clock = Objects.requireNonNull(clock);
    }

    /** Reserves a book that has no available copy at the branch. */
    public synchronized Reservation reserve(String patronId, String isbn, String branchId) {
        Patron patron = patronService.getPatron(patronId);
        Book book = bookService.getBook(isbn);
        branchService.getBranch(branchId);

        if (inventoryService.getCopies(book.getIsbn(), branchId).isEmpty()) {
            throw new InvalidOperationException("Branch " + branchId + " does not stock " + book.getIsbn());
        }
        if (inventoryService.isAvailable(book.getIsbn(), branchId)) {
            throw new InvalidOperationException("'" + book.getTitle() + "' is available at " + branchId
                    + " - check it out instead of reserving");
        }
        boolean alreadyReserved = !reservationRepository.findWhere(r -> r.isOpen()
                && r.getPatronId().equals(patronId) && r.getIsbn().equals(book.getIsbn())).isEmpty();
        if (alreadyReserved) {
            throw new InvalidOperationException("Patron " + patronId + " already has a reservation for " + book.getIsbn());
        }

        Reservation reservation = new Reservation(reservationIds.next(), book.getIsbn(), patron.getId(), branchId,
                LocalDateTime.now(clock));
        reservationRepository.save(reservation);
        queue(book.getIsbn(), branchId).addLast(reservation);
        log.info("Reservation {} created: {} for patron {} at {} (position {})", reservation.getId(),
                book.getTitle(), patronId, branchId, queue(book.getIsbn(), branchId).size());
        return reservation;
    }

    public synchronized void cancel(String reservationId) {
        Reservation reservation = getReservation(reservationId);
        boolean wasReady = reservation.getStatus() == Reservation.Status.READY_FOR_PICKUP;
        reservation.cancel();
        queue(reservation.getIsbn(), reservation.getBranchId()).remove(reservation);
        log.info("Reservation {} cancelled", reservationId);

        if (wasReady) {
            // Free the held copy and offer it to the next patron in line.
            reservation.getAssignedCopyId().flatMap(copyRepository::findById).ifPresent(copy -> {
                copy.releaseHold();
                assignToNextInLine(copy);
            });
        }
    }

    public Reservation getReservation(String reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new EntityNotFoundException("Reservation", reservationId));
    }

    public List<Reservation> getReservationsForPatron(String patronId) {
        return reservationRepository.findWhere(r -> r.getPatronId().equals(patronId));
    }

    @Override
    public synchronized void onReturn(LendingRecord record, BookCopy copy) {
        assignToNextInLine(copy);
    }

    @Override
    public synchronized void onCheckout(LendingRecord record, BookCopy copy) {
        reservationRepository.findWhere(r -> r.getStatus() == Reservation.Status.READY_FOR_PICKUP
                        && r.getPatronId().equals(record.getPatronId())
                        && r.getAssignedCopyId().filter(copy.getCopyId()::equals).isPresent())
                .forEach(r -> {
                    r.markFulfilled();
                    log.info("Reservation {} fulfilled", r.getId());
                });
    }

    private void assignToNextInLine(BookCopy copy) {
        Deque<Reservation> queue = queue(copy.getIsbn(), copy.getBranchId());
        Reservation next = queue.pollFirst();
        if (next == null) {
            return;
        }
        copy.holdFor(next.getPatronId());
        next.markReady(copy.getCopyId());
        Patron patron = patronService.getPatron(next.getPatronId());
        Book book = bookService.getBook(copy.getIsbn());
        log.info("Copy {} held for patron {} (reservation {})", copy.getCopyId(), patron.getId(), next.getId());
        notificationService.notify(patron, NotificationType.RESERVATION_READY,
                String.format("'%s' is now available for pickup at %s (copy %s).",
                        book.getTitle(), branchService.getBranch(copy.getBranchId()).getName(), copy.getCopyId()));
    }

    private Deque<Reservation> queue(String isbn, String branchId) {
        return queues.computeIfAbsent(isbn + "|" + branchId, k -> new ArrayDeque<>());
    }
}
