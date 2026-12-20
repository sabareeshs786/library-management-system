package com.library.exception;

/** An operation that is not allowed in the current state (e.g. returning a copy that is not borrowed). */
public class InvalidOperationException extends LibraryException {
    public InvalidOperationException(String message) {
        super(message);
    }
}
