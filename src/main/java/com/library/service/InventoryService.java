package com.library.service;

import com.library.exception.EntityNotFoundException;
import com.library.exception.InvalidOperationException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.CopyStatus;
import com.library.repository.Repository;
import com.library.util.IdGenerator;
import com.library.util.Validation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Tracks physical copies: which exist, where they are, and whether they are available or borrowed. */
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final Repository<BookCopy, String> copyRepository;
    private final BookService bookService;
    private final BranchService branchService;
    private final IdGenerator copyIds = new IdGenerator("C");

    public InventoryService(Repository<BookCopy, String> copyRepository, BookService bookService,
                            BranchService branchService) {
        this.copyRepository = Objects.requireNonNull(copyRepository);
        this.bookService = Objects.requireNonNull(bookService);
        this.branchService = Objects.requireNonNull(branchService);
    }

    public List<BookCopy> addCopies(String isbn, String branchId, int count) {
        Validation.requirePositive(count, "count");
        Book book = bookService.getBook(isbn);
        branchService.getBranch(branchId);
        List<BookCopy> created = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            created.add(copyRepository.save(new BookCopy(copyIds.next(), book.getIsbn(), branchId)));
        }
        log.info("Added {} copies of {} to branch {}", count, book.getIsbn(), branchId);
        return created;
    }

    public void removeCopy(String copyId) {
        BookCopy copy = getCopy(copyId);
        if (copy.getStatus() != CopyStatus.AVAILABLE) {
            throw new InvalidOperationException("Copy " + copyId + " is " + copy.getStatus() + " and cannot be removed");
        }
        copyRepository.deleteById(copyId);
        log.info("Removed copy {}", copyId);
    }

    public BookCopy getCopy(String copyId) {
        return copyRepository.findById(copyId).orElseThrow(() -> new EntityNotFoundException("Copy", copyId));
    }

    public List<BookCopy> getCopies(String isbn, String branchId) {
        String normalized = Book.normalizeIsbn(isbn);
        return copyRepository.findWhere(c -> c.getIsbn().equals(normalized) && c.getBranchId().equals(branchId));
    }

    public List<BookCopy> getAvailableCopies(String isbn, String branchId) {
        return getCopies(isbn, branchId).stream().filter(c -> c.getStatus() == CopyStatus.AVAILABLE).toList();
    }

    public boolean isAvailable(String isbn, String branchId) {
        return !getAvailableCopies(isbn, branchId).isEmpty();
    }

    public List<BookCopy> getCopiesByStatus(CopyStatus status) {
        return copyRepository.findWhere(c -> c.getStatus() == status);
    }

    public List<BookCopy> getAvailableCopies() {
        return getCopiesByStatus(CopyStatus.AVAILABLE);
    }

    public List<BookCopy> getBorrowedCopies() {
        return getCopiesByStatus(CopyStatus.BORROWED);
    }

    /** Count of copies per status at a branch. */
    public Map<CopyStatus, Long> getBranchSummary(String branchId) {
        branchService.getBranch(branchId);
        Map<CopyStatus, Long> summary = new EnumMap<>(CopyStatus.class);
        for (CopyStatus s : CopyStatus.values()) {
            summary.put(s, 0L);
        }
        copyRepository.findWhere(c -> c.getBranchId().equals(branchId))
                .forEach(c -> summary.merge(c.getStatus(), 1L, Long::sum));
        return summary;
    }
}
