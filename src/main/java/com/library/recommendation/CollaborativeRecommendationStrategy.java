package com.library.recommendation;

import com.library.model.Book;
import com.library.model.Patron;
import com.library.repository.Repository;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Collaborative filtering ("patrons who borrowed what you borrowed also borrowed...").
 * Each other patron's books are weighted by how many books they have in common with this patron.
 */
public class CollaborativeRecommendationStrategy extends AbstractScoringRecommendationStrategy {

    private final Repository<Patron, String> patronRepository;

    public CollaborativeRecommendationStrategy(Repository<Book, String> bookRepository,
                                               Repository<Patron, String> patronRepository) {
        super(bookRepository);
        this.patronRepository = Objects.requireNonNull(patronRepository);
    }

    @Override
    protected Map<Book, Double> computeScores(Patron patron, Set<String> alreadyRead) {
        Map<Book, Double> scores = new HashMap<>();
        if (alreadyRead.isEmpty()) {
            return scores;
        }
        for (Patron other : patronRepository.findAll()) {
            if (other.equals(patron)) {
                continue;
            }
            Set<String> theirs = readIsbns(other);
            Set<String> overlap = new HashSet<>(theirs);
            overlap.retainAll(alreadyRead);
            if (overlap.isEmpty()) {
                continue;
            }
            double similarity = overlap.size();
            for (String isbn : theirs) {
                if (!alreadyRead.contains(isbn)) {
                    bookRepository.findById(isbn).ifPresent(b -> scores.merge(b, similarity, Double::sum));
                }
            }
        }
        return scores;
    }
}
