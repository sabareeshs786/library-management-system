package com.library.recommendation;

import com.library.model.Book;
import com.library.model.Patron;
import com.library.repository.Repository;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Content-based: scores books by how well their genre and author match the patron's
 * stated genre preferences and the genres/authors they have borrowed before.
 */
public class PreferenceBasedRecommendationStrategy extends AbstractScoringRecommendationStrategy {

    private static final double PREFERRED_GENRE_WEIGHT = 3.0;
    private static final double HISTORY_GENRE_WEIGHT = 2.0;
    private static final double HISTORY_AUTHOR_WEIGHT = 1.5;

    public PreferenceBasedRecommendationStrategy(Repository<Book, String> bookRepository) {
        super(bookRepository);
    }

    @Override
    protected Map<Book, Double> computeScores(Patron patron, Set<String> alreadyRead) {
        Map<String, Integer> genreCounts = new HashMap<>();
        Map<String, Integer> authorCounts = new HashMap<>();
        for (String isbn : alreadyRead) {
            bookRepository.findById(isbn).ifPresent(b -> {
                genreCounts.merge(b.getGenre().toLowerCase(), 1, Integer::sum);
                authorCounts.merge(b.getAuthor().toLowerCase(), 1, Integer::sum);
            });
        }

        Map<Book, Double> scores = new HashMap<>();
        for (Book book : bookRepository.findAll()) {
            String genre = book.getGenre().toLowerCase();
            double score = 0;
            if (patron.getPreferredGenres().contains(genre)) {
                score += PREFERRED_GENRE_WEIGHT;
            }
            score += HISTORY_GENRE_WEIGHT * genreCounts.getOrDefault(genre, 0);
            score += HISTORY_AUTHOR_WEIGHT * authorCounts.getOrDefault(book.getAuthor().toLowerCase(), 0);
            scores.put(book, score);
        }
        return scores;
    }
}
