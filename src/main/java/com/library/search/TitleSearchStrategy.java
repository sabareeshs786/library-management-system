package com.library.search;

import com.library.model.Book;

/** Case-insensitive partial match on the title. */
public class TitleSearchStrategy implements SearchStrategy {
    @Override
    public boolean matches(Book book, String query) {
        return book.getTitle().toLowerCase().contains(query.trim().toLowerCase());
    }
}
