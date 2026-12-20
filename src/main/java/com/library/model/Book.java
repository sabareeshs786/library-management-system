package com.library.model;

import com.library.util.Validation;

import java.time.Year;
import java.util.Objects;

/**
 * Bibliographic information about a title. Physical copies are modelled by {@link BookCopy},
 * so a single Book can have many copies spread across branches.
 */
public class Book {

    private final String isbn;
    private String title;
    private String author;
    private int publicationYear;
    private String genre;

    public Book(String isbn, String title, String author, int publicationYear, String genre) {
        this.isbn = normalizeIsbn(Validation.requireText(isbn, "isbn"));
        setTitle(title);
        setAuthor(author);
        setPublicationYear(publicationYear);
        setGenre(genre);
    }

    /** Strips hyphens and whitespace so "978-0-13-468599-1" and "9780134685991" are the same ISBN. */
    public static String normalizeIsbn(String isbn) {
        return isbn == null ? null : isbn.replaceAll("[\\s-]", "");
    }

    public String getIsbn() { return isbn; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public int getPublicationYear() { return publicationYear; }
    public String getGenre() { return genre; }

    public void setTitle(String title) {
        this.title = Validation.requireText(title, "title");
    }

    public void setAuthor(String author) {
        this.author = Validation.requireText(author, "author");
    }

    public void setPublicationYear(int publicationYear) {
        int currentYear = Year.now().getValue();
        if (publicationYear < 0 || publicationYear > currentYear) {
            throw new IllegalArgumentException("publicationYear must be between 0 and " + currentYear);
        }
        this.publicationYear = publicationYear;
    }

    public void setGenre(String genre) {
        this.genre = Validation.requireText(genre, "genre");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Book other)) return false;
        return isbn.equals(other.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return String.format("'%s' by %s (%d) [ISBN %s, %s]", title, author, publicationYear, isbn, genre);
    }
}
