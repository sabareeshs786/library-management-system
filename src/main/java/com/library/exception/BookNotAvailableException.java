package com.library.exception;

public class BookNotAvailableException extends LibraryException {
    public BookNotAvailableException(String isbn, String branchId) {
        super("No copy of ISBN " + isbn + " is available at branch " + branchId);
    }
}
