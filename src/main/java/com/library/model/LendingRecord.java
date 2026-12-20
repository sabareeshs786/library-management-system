package com.library.model;

import com.library.exception.InvalidOperationException;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** One checkout of one copy by one patron. Together these form a patron's borrowing history. */
public class LendingRecord {

    private final String id;
    private final String copyId;
    private final String isbn;
    private final String patronId;
    private final String branchId;
    private final LocalDate checkoutDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;

    public LendingRecord(String id, String copyId, String isbn, String patronId, String branchId,
                         LocalDate checkoutDate, LocalDate dueDate) {
        this.id = Objects.requireNonNull(id);
        this.copyId = Objects.requireNonNull(copyId);
        this.isbn = Objects.requireNonNull(isbn);
        this.patronId = Objects.requireNonNull(patronId);
        this.branchId = Objects.requireNonNull(branchId);
        this.checkoutDate = Objects.requireNonNull(checkoutDate);
        this.dueDate = Objects.requireNonNull(dueDate);
    }

    public String getId() { return id; }
    public String getCopyId() { return copyId; }
    public String getIsbn() { return isbn; }
    public String getPatronId() { return patronId; }
    public String getBranchId() { return branchId; }
    public LocalDate getCheckoutDate() { return checkoutDate; }
    public LocalDate getDueDate() { return dueDate; }
    public Optional<LocalDate> getReturnDate() { return Optional.ofNullable(returnDate); }

    public boolean isActive() {
        return returnDate == null;
    }

    public boolean isOverdue(LocalDate today) {
        LocalDate reference = returnDate != null ? returnDate : today;
        return reference.isAfter(dueDate);
    }

    public void markReturned(LocalDate date) {
        if (!isActive()) {
            throw new InvalidOperationException("Lending record " + id + " is already closed");
        }
        this.returnDate = Objects.requireNonNull(date);
    }

    @Override
    public String toString() {
        return String.format("%s: copy %s (ISBN %s) out %s, due %s, returned %s",
                id, copyId, isbn, checkoutDate, dueDate, returnDate == null ? "-" : returnDate);
    }
}
