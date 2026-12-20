package com.library.factory;

import com.library.model.FacultyPatron;
import com.library.model.GeneralPatron;
import com.library.model.Patron;
import com.library.model.PatronType;
import com.library.model.StudentPatron;

import java.util.Objects;

/**
 * Factory pattern: callers ask for a patron of a {@link PatronType} and never depend on the
 * concrete subclasses. Adding a new membership type only touches this class and the enum.
 */
public final class PatronFactory {

    private PatronFactory() {
    }

    public static Patron create(PatronType type, String id, String name, String email) {
        Objects.requireNonNull(type, "type");
        return switch (type) {
            case STUDENT -> new StudentPatron(id, name, email);
            case GENERAL -> new GeneralPatron(id, name, email);
            case FACULTY -> new FacultyPatron(id, name, email);
        };
    }
}
