package com.library.search;

import com.library.model.Book;

/** Strategy pattern: each implementation decides whether a book matches a query. */
public interface SearchStrategy {

    boolean matches(Book book, String query);

    /** Combines strategies so a book matches if any of them matches. */
    static SearchStrategy anyOf(SearchStrategy... strategies) {
        return (book, query) -> {
            for (SearchStrategy s : strategies) {
                if (s.matches(book, query)) {
                    return true;
                }
            }
            return false;
        };
    }
}
