package com.library.model;

import com.library.util.Validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A library member. Concrete subclasses define membership-specific lending rules
 * (borrow limit, loan period), which the lending process uses polymorphically.
 */
public abstract class Patron {

    private final String id;
    private String name;
    private String email;
    private final Set<String> preferredGenres = new LinkedHashSet<>();
    private final List<LendingRecord> borrowingHistory = new ArrayList<>();

    protected Patron(String id, String name, String email) {
        this.id = Validation.requireText(id, "id");
        setName(name);
        setEmail(email);
    }

    public abstract PatronType getType();

    /** Maximum number of books the patron may hold at once. */
    public abstract int getMaxBorrowLimit();

    /** Number of days a book may be kept. */
    public abstract int getLoanPeriodDays();

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }

    public void setName(String name) {
        this.name = Validation.requireText(name, "name");
    }

    public void setEmail(String email) {
        String value = Validation.requireText(email, "email");
        if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Invalid email: " + email);
        }
        this.email = value;
    }

    public Set<String> getPreferredGenres() {
        return Collections.unmodifiableSet(preferredGenres);
    }

    public void addPreferredGenre(String genre) {
        preferredGenres.add(Validation.requireText(genre, "genre").toLowerCase());
    }

    public void removePreferredGenre(String genre) {
        if (genre != null) {
            preferredGenres.remove(genre.trim().toLowerCase());
        }
    }

    public List<LendingRecord> getBorrowingHistory() {
        return Collections.unmodifiableList(borrowingHistory);
    }

    public void addLendingRecord(LendingRecord record) {
        borrowingHistory.add(Objects.requireNonNull(record));
    }

    public long getActiveLoanCount() {
        return borrowingHistory.stream().filter(LendingRecord::isActive).count();
    }

    public boolean canBorrow() {
        return getActiveLoanCount() < getMaxBorrowLimit();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Patron other)) return false;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return String.format("%s %s <%s> [%s]", id, name, email, getType());
    }
}
