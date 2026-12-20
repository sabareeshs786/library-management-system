package com.library.exception;

public class BorrowLimitExceededException extends LibraryException {
    public BorrowLimitExceededException(String patronId, int limit) {
        super("Patron " + patronId + " has reached the borrow limit of " + limit);
    }
}
