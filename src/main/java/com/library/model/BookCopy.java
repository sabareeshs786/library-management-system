package com.library.model;

import com.library.exception.InvalidOperationException;
import com.library.util.Validation;

import java.util.Objects;
import java.util.Optional;

/**
 * A physical copy of a {@link Book} located at a {@link Branch}.
 * State transitions are guarded here so no service can put a copy into an inconsistent state.
 */
public class BookCopy {

    private final String copyId;
    private final String isbn;
    private String branchId;
    private CopyStatus status = CopyStatus.AVAILABLE;
    private String heldForPatronId;

    public BookCopy(String copyId, String isbn, String branchId) {
        this.copyId = Validation.requireText(copyId, "copyId");
        this.isbn = Validation.requireText(isbn, "isbn");
        this.branchId = Validation.requireText(branchId, "branchId");
    }

    public String getCopyId() { return copyId; }
    public String getIsbn() { return isbn; }
    public String getBranchId() { return branchId; }
    public CopyStatus getStatus() { return status; }
    public Optional<String> getHeldForPatronId() { return Optional.ofNullable(heldForPatronId); }

    /** True if the given patron may check this copy out right now. */
    public boolean isBorrowableBy(String patronId) {
        return status == CopyStatus.AVAILABLE
                || (status == CopyStatus.ON_HOLD && Objects.equals(heldForPatronId, patronId));
    }

    public void checkOut(String patronId) {
        if (!isBorrowableBy(patronId)) {
            throw new InvalidOperationException("Copy " + copyId + " cannot be borrowed by " + patronId
                    + " (status " + status + ")");
        }
        status = CopyStatus.BORROWED;
        heldForPatronId = null;
    }

    public void checkIn() {
        if (status != CopyStatus.BORROWED) {
            throw new InvalidOperationException("Copy " + copyId + " is not borrowed");
        }
        status = CopyStatus.AVAILABLE;
    }

    public void holdFor(String patronId) {
        if (status != CopyStatus.AVAILABLE) {
            throw new InvalidOperationException("Only available copies can be put on hold");
        }
        status = CopyStatus.ON_HOLD;
        heldForPatronId = Validation.requireText(patronId, "patronId");
    }

    public void releaseHold() {
        if (status != CopyStatus.ON_HOLD) {
            throw new InvalidOperationException("Copy " + copyId + " is not on hold");
        }
        status = CopyStatus.AVAILABLE;
        heldForPatronId = null;
    }

    public void moveTo(String newBranchId) {
        if (status != CopyStatus.AVAILABLE) {
            throw new InvalidOperationException("Only available copies can be transferred (copy "
                    + copyId + " is " + status + ")");
        }
        this.branchId = Validation.requireText(newBranchId, "branchId");
    }

    @Override
    public String toString() {
        return copyId + "[" + isbn + " @" + branchId + ", " + status + "]";
    }
}
