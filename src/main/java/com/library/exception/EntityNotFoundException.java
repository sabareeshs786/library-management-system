package com.library.exception;

public class EntityNotFoundException extends LibraryException {
    public EntityNotFoundException(String entity, String id) {
        super(entity + " not found: " + id);
    }
}
