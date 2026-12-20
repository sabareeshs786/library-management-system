package com.library.search;

import com.library.model.Book;

/** Case-insensitive partial match on the author. */
public class AuthorSearchStrategy implements SearchStrategy {
    @Override
    public boolean matches(Book book, String query) {
        return book.getAuthor().toLowerCase().contains(query.trim().toLowerCase());
    }
}
