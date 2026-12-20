package com.library.search;

import com.library.model.Book;

/** Exact match on the ISBN, ignoring hyphens and whitespace. */
public class IsbnSearchStrategy implements SearchStrategy {
    @Override
    public boolean matches(Book book, String query) {
        return book.getIsbn().equals(Book.normalizeIsbn(query));
    }
}
