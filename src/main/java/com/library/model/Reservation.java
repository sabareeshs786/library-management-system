package com.library.model;

import com.library.exception.InvalidOperationException;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class Reservation {

    public enum Status { PENDING, READY_FOR_PICKUP, FULFILLED, CANCELLED }

    private final String id;
    private final String isbn;
    private final String patronId;
    private final String branchId;
    private final LocalDateTime createdAt;
    private Status status = Status.PENDING;
    private String assignedCopyId;

    public Reservation(String id, String isbn, String patronId, String branchId, LocalDateTime createdAt) {
        this.id = Objects.requireNonNull(id);
        this.isbn = Objects.requireNonNull(isbn);
        this.patronId = Objects.requireNonNull(patronId);
        this.branchId = Objects.requireNonNull(branchId);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public String getId() { return id; }
    public String getIsbn() { return isbn; }
    public String getPatronId() { return patronId; }
    public String getBranchId() { return branchId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Status getStatus() { return status; }
    public Optional<String> getAssignedCopyId() { return Optional.ofNullable(assignedCopyId); }

    public boolean isOpen() {
        return status == Status.PENDING || status == Status.READY_FOR_PICKUP;
    }

    public void markReady(String copyId) {
        requireStatus(Status.PENDING);
        this.assignedCopyId = Objects.requireNonNull(copyId);
        this.status = Status.READY_FOR_PICKUP;
    }

    public void markFulfilled() {
        requireStatus(Status.READY_FOR_PICKUP);
        this.status = Status.FULFILLED;
    }

    public void cancel() {
        if (!isOpen()) {
            throw new InvalidOperationException("Reservation " + id + " is already " + status);
        }
        this.status = Status.CANCELLED;
    }

    private void requireStatus(Status expected) {
        if (status != expected) {
            throw new InvalidOperationException("Reservation " + id + " is " + status + ", expected " + expected);
        }
    }

    @Override
    public String toString() {
        return String.format("%s: ISBN %s for %s @%s [%s]", id, isbn, patronId, branchId, status);
    }
}
