package com.library;

import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.model.Reservation;
import com.library.notification.NotificationService;
import com.library.recommendation.PreferenceBasedRecommendationStrategy;
import com.library.repository.InMemoryRepository;
import com.library.repository.Repository;
import com.library.service.BookService;
import com.library.service.BranchService;
import com.library.service.InventoryService;
import com.library.service.LendingService;
import com.library.service.PatronService;
import com.library.service.RecommendationService;
import com.library.service.ReservationService;

import java.time.Clock;

/**
 * Facade / composition root. Wires repositories and services together so clients have
 * a single entry point. All dependencies are injected through constructors.
 */
public class Library {

    private final Repository<Book, String> bookRepository = new InMemoryRepository<>(Book::getIsbn);
    private final Repository<BookCopy, String> copyRepository = new InMemoryRepository<>(BookCopy::getCopyId);
    private final Repository<Branch, String> branchRepository = new InMemoryRepository<>(Branch::getId);
    private final Repository<Patron, String> patronRepository = new InMemoryRepository<>(Patron::getId);
    private final Repository<LendingRecord, String> lendingRepository = new InMemoryRepository<>(LendingRecord::getId);
    private final Repository<Reservation, String> reservationRepository = new InMemoryRepository<>(Reservation::getId);

    private final BookService bookService;
    private final BranchService branchService;
    private final InventoryService inventoryService;
    private final PatronService patronService;
    private final LendingService lendingService;
    private final NotificationService notificationService;
    private final ReservationService reservationService;
    private final RecommendationService recommendationService;

    public Library() {
        this(Clock.systemDefaultZone());
    }

    public Library(Clock clock) {
        bookService = new BookService(bookRepository, copyRepository);
        branchService = new BranchService(branchRepository, copyRepository);
        inventoryService = new InventoryService(copyRepository, bookService, branchService);
        patronService = new PatronService(patronRepository);
        lendingService = new LendingService(copyRepository, lendingRepository, bookService, patronService,
                branchService, clock);
        notificationService = new NotificationService(clock);
        reservationService = new ReservationService(reservationRepository, copyRepository, bookService,
                patronService, branchService, inventoryService, notificationService, clock);
        lendingService.addListener(reservationService);
        recommendationService = new RecommendationService(patronService,
                new PreferenceBasedRecommendationStrategy(bookRepository));
    }

    public BookService books() { return bookService; }
    public BranchService branches() { return branchService; }
    public InventoryService inventory() { return inventoryService; }
    public PatronService patrons() { return patronService; }
    public LendingService lending() { return lendingService; }
    public NotificationService notifications() { return notificationService; }
    public ReservationService reservations() { return reservationService; }
    public RecommendationService recommendations() { return recommendationService; }

    /** Read-only access for building alternative recommendation strategies. */
    public Repository<Book, String> bookRepository() { return bookRepository; }
    public Repository<Patron, String> patronRepository() { return patronRepository; }
}
