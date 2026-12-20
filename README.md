# Library Management System

A Java 17 library management system built as a low-level design exercise. It covers books, patrons, lending,
inventory, multiple branches, reservations with notifications, and recommendations. Everything is in memory:
there is no database and no external API.

## Build and run

Requirements: JDK 17+ and Maven 3.8+.

```bash
mvn test                  # run the unit tests
mvn compile exec:java     # run the demo (com.library.Main)
```

Logs go to the console and to `logs/library.log`. Logging uses SLF4J with Logback.

## Features

| Area | Where | What it does |
|---|---|---|
| Book management | `BookService` | Add, update and remove books. Search by title, author or ISBN. A book can't be removed while any copy is borrowed or on hold. |
| Patron management | `PatronService`, `Patron` | Register and update patrons, keep genre preferences, and track borrowing history. Emails must be unique. |
| Lending | `LendingService` | Check out and return books. Enforces each patron type's borrow limit and loan period. Logs late returns. |
| Inventory | `InventoryService` | Track physical copies per branch with status `AVAILABLE`, `BORROWED` or `ON_HOLD`, plus per-branch summaries. |
| Multi-branch *(ext.)* | `BranchService` | Manage branches and transfer available copies between them. |
| Reservations *(ext.)* | `ReservationService` | Keeps a FIFO queue per book and branch. A returned copy is held for the next patron in the queue, and that patron is notified. If a reservation is cancelled while its copy is held, the copy goes to the next patron. |
| Recommendations *(ext.)* | `RecommendationService` | Two algorithms you can swap: preference/content-based and collaborative filtering. |

### Key modelling decision: `Book` vs `BookCopy`
`Book` holds the catalogue data (ISBN, title, author, year, genre). `BookCopy` is one physical item, with its own
branch and status. This split makes several things straightforward: one title can have several copies, copies
can sit in different branches and move between them, and availability is tracked per copy.

## Design patterns

| Pattern | Classes | Why |
|---|---|---|
| **Strategy** | `SearchStrategy` (+ `Title/Author/IsbnSearchStrategy`, `anyOf` composition) | New search criteria can be added without changing `BookService`. |
| **Strategy** | `RecommendationStrategy` (+ `PreferenceBased…`, `Collaborative…`) | The recommendation algorithm can be changed at runtime with `RecommendationService.setStrategy`. |
| **Observer** | `NotificationService` → `NotificationObserver` (`Email…`, `InApp…`) | Delivery channels are added by subscribing. If one channel fails, the others still get the notification. |
| **Observer** | `LendingService` → `LendingEventListener` (`ReservationService`) | The lending code doesn't know about reservations. Reservations respond to checkout and return events. |
| **Factory** | `PatronFactory` | Creates the right `Patron` subclass from a `PatronType`. |
| **Template Method** | `AbstractScoringRecommendationStrategy` | Handles the shared steps (exclude books already read, pick the top-k). Subclasses only provide the scores. |
| **Repository** | `Repository<T,ID>`, `InMemoryRepository` | Keeps storage separate from business logic. |
| **Facade** | `Library` | Wires all the services together and is the single entry point. |

## OOP and SOLID

- **Encapsulation:** state changes go through guarded methods (`BookCopy.checkOut/holdFor/moveTo`,
  `Reservation.markReady`). Collections are only exposed as read-only views.
- **Inheritance and polymorphism:** `Patron` is abstract. `StudentPatron` (3 books / 14 days), `GeneralPatron`
  (5 / 21) and `FacultyPatron` (10 / 30) each set their own limits, and `LendingService` uses them without
  checking the type.
- **Abstraction:** services depend on interfaces (`Repository`, `SearchStrategy`, `RecommendationStrategy`,
  `NotificationObserver`).
- **S (single responsibility):** each service handles one area: books, patrons, inventory, lending, branches,
  reservations or recommendations.
- **O (open/closed):** new search types, recommendation algorithms, notification channels or lending listeners
  can be added without changing existing classes.
- **L (Liskov substitution):** any `Patron` subtype works wherever a `Patron` is expected.
- **I (interface segregation):** the interfaces are small. `LendingEventListener` has default methods, so a
  listener only overrides the events it needs.
- **D (dependency inversion):** dependencies are passed in through constructors and typed as abstractions. A
  `Clock` is also injected, so tests can control dates.

## Class diagram

```mermaid
classDiagram
    direction LR

    class Library {
        +books() BookService
        +patrons() PatronService
        +inventory() InventoryService
        +lending() LendingService
        +branches() BranchService
        +reservations() ReservationService
        +recommendations() RecommendationService
        +notifications() NotificationService
    }

    class Book {
        -String isbn
        -String title
        -String author
        -int publicationYear
        -String genre
    }
    class BookCopy {
        -String copyId
        -String isbn
        -String branchId
        -CopyStatus status
        -String heldForPatronId
        +checkOut(patronId)
        +checkIn()
        +holdFor(patronId)
        +moveTo(branchId)
    }
    class CopyStatus {
        <<enumeration>>
        AVAILABLE
        BORROWED
        ON_HOLD
    }
    class Branch {
        -String id
        -String name
        -String address
    }
    class Patron {
        <<abstract>>
        -String id
        -String name
        -String email
        -Set~String~ preferredGenres
        -List~LendingRecord~ borrowingHistory
        +getMaxBorrowLimit()* int
        +getLoanPeriodDays()* int
        +canBorrow() boolean
    }
    class StudentPatron
    class GeneralPatron
    class FacultyPatron
    class PatronFactory {
        +create(PatronType, id, name, email)$ Patron
    }
    class LendingRecord {
        -String id
        -String copyId
        -String patronId
        -LocalDate checkoutDate
        -LocalDate dueDate
        -LocalDate returnDate
        +isOverdue(today) boolean
    }
    class Reservation {
        -String id
        -String isbn
        -String patronId
        -String branchId
        -Status status
    }

    class Repository~T,ID~ {
        <<interface>>
        +save(T) T
        +findById(ID) Optional~T~
        +findWhere(Predicate) List~T~
        +deleteById(ID) boolean
    }
    class InMemoryRepository~T,ID~

    class BookService {
        +addBook(Book)
        +updateBook(...)
        +removeBook(isbn)
        +search(SearchStrategy, query)
    }
    class PatronService {
        +registerPatron(type, name, email)
        +updatePatron(...)
        +getBorrowingHistory(id)
    }
    class InventoryService {
        +addCopies(isbn, branchId, n)
        +getAvailableCopies()
        +getBorrowedCopies()
        +getBranchSummary(branchId)
    }
    class LendingService {
        +checkout(patronId, isbn, branchId) LendingRecord
        +returnBook(copyId) LendingRecord
        +addListener(LendingEventListener)
    }
    class BranchService {
        +addBranch(Branch)
        +transferCopy(copyId, branchId)
    }
    class ReservationService {
        -Map~String, Deque~Reservation~~ queues
        +reserve(patronId, isbn, branchId)
        +cancel(reservationId)
    }
    class RecommendationService {
        +setStrategy(RecommendationStrategy)
        +recommend(patronId, limit) List~Book~
    }

    class LendingEventListener {
        <<interface>>
        +onCheckout(record, copy)
        +onReturn(record, copy)
    }
    class SearchStrategy {
        <<interface>>
        +matches(Book, query) boolean
    }
    class TitleSearchStrategy
    class AuthorSearchStrategy
    class IsbnSearchStrategy

    class RecommendationStrategy {
        <<interface>>
        +recommend(Patron, limit) List~Book~
    }
    class AbstractScoringRecommendationStrategy {
        <<abstract>>
        #computeScores(Patron, read)* Map
    }
    class PreferenceBasedRecommendationStrategy
    class CollaborativeRecommendationStrategy

    class NotificationService {
        +subscribe(NotificationObserver)
        +notify(patron, type, message)
    }
    class NotificationObserver {
        <<interface>>
        +onNotification(Notification)
    }
    class EmailNotificationObserver
    class InAppNotificationObserver

    Patron <|-- StudentPatron
    Patron <|-- GeneralPatron
    Patron <|-- FacultyPatron
    PatronFactory ..> Patron : creates
    Patron "1" o-- "*" LendingRecord : history
    Book "1" -- "*" BookCopy : copies
    Branch "1" -- "*" BookCopy : holds
    BookCopy --> CopyStatus
    LendingRecord --> BookCopy
    Reservation --> Book

    Repository <|.. InMemoryRepository

    Library *-- BookService
    Library *-- PatronService
    Library *-- InventoryService
    Library *-- LendingService
    Library *-- BranchService
    Library *-- ReservationService
    Library *-- RecommendationService
    Library *-- NotificationService

    BookService --> Repository
    BookService ..> SearchStrategy
    SearchStrategy <|.. TitleSearchStrategy
    SearchStrategy <|.. AuthorSearchStrategy
    SearchStrategy <|.. IsbnSearchStrategy

    PatronService ..> PatronFactory
    LendingService --> PatronService
    LendingService --> BookService
    LendingService "1" o-- "*" LendingEventListener : notifies
    LendingEventListener <|.. ReservationService
    ReservationService --> NotificationService
    ReservationService --> InventoryService
    NotificationService "1" o-- "*" NotificationObserver : notifies
    NotificationObserver <|.. EmailNotificationObserver
    NotificationObserver <|.. InAppNotificationObserver

    RecommendationService --> RecommendationStrategy
    RecommendationStrategy <|.. AbstractScoringRecommendationStrategy
    AbstractScoringRecommendationStrategy <|-- PreferenceBasedRecommendationStrategy
    AbstractScoringRecommendationStrategy <|-- CollaborativeRecommendationStrategy
```

## Recommendation algorithms

- **Preference-based (default):** each book's score is
  3 × (book's genre is one of the patron's preferred genres)
  + 2 × (number of books in that genre the patron has borrowed)
  + 1.5 × (number of books by that author the patron has borrowed).
- **Collaborative:** a book gets points from each other patron who borrowed it. The points equal the number of
  borrowed books that patron shares with you.
- Both exclude books the patron has already borrowed. Both pick the top *k* with a bounded min-heap
  (`PriorityQueue`), which takes **O(n log k)** time instead of sorting every candidate.

## Project layout

```
src/main/java/com/library
├── Library.java, Main.java      facade + demo
├── model/                       Book, BookCopy, Branch, Patron (+subtypes), LendingRecord, Reservation
├── service/                     Book/Patron/Inventory/Lending/Branch/Reservation/Recommendation services
├── repository/                  Repository interface + in-memory implementation
├── search/                      search strategies
├── recommendation/              recommendation strategies
├── notification/                observer-based notifications
├── factory/                     PatronFactory
├── exception/                   LibraryException hierarchy
└── util/                        validation, id generation
```

## Assumptions

- ISBNs are normalised by removing hyphens and spaces.
- A patron can't reserve a book that has a copy available at that branch. In that case, they should check it
  out instead.
- Only `AVAILABLE` copies can be transferred or removed.
- The public service methods that change state (`checkout`, `returnBook`, `reserve`, `cancel`) are
  `synchronized`. That is enough for this in-memory version.
