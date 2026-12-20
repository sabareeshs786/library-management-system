package com.library.recommendation;

import com.library.model.Book;
import com.library.model.Patron;

import java.util.List;

/** Strategy pattern: pluggable recommendation algorithms. */
public interface RecommendationStrategy {
    List<Book> recommend(Patron patron, int limit);
}
