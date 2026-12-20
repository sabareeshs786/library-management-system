package com.library.exception;

/** Base type of all business-rule violations raised by the library system. */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }
}
