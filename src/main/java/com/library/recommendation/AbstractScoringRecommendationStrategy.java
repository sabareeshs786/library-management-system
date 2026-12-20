package com.library.recommendation;

import com.library.model.Book;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.repository.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Template Method pattern: subclasses only compute a score per candidate book; this class
 * excludes already-read books and selects the top-k with a bounded min-heap in O(n log k).
 */
public abstract class AbstractScoringRecommendationStrategy implements RecommendationStrategy {

    protected final Repository<Book, String> bookRepository;

    protected AbstractScoringRecommendationStrategy(Repository<Book, String> bookRepository) {
        this.bookRepository = Objects.requireNonNull(bookRepository);
    }

    @Override
    public final List<Book> recommend(Patron patron, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Set<String> alreadyRead = readIsbns(patron);
        Map<Book, Double> scores = computeScores(patron, alreadyRead);

        Comparator<Map.Entry<Book, Double>> byScore = Map.Entry.<Book, Double>comparingByValue()
                .thenComparing(e -> e.getKey().getTitle(), Comparator.reverseOrder());
        PriorityQueue<Map.Entry<Book, Double>> heap = new PriorityQueue<>(byScore);
        for (Map.Entry<Book, Double> entry : scores.entrySet()) {
            if (entry.getValue() <= 0 || alreadyRead.contains(entry.getKey().getIsbn())) {
                continue;
            }
            heap.offer(entry);
            if (heap.size() > limit) {
                heap.poll();
            }
        }
        List<Map.Entry<Book, Double>> top = new ArrayList<>(heap);
        top.sort(byScore.reversed());
        return top.stream().map(Map.Entry::getKey).toList();
    }

    /** Scores candidate books; books with a score of zero or less are not recommended. */
    protected abstract Map<Book, Double> computeScores(Patron patron, Set<String> alreadyReadIsbns);

    protected static Set<String> readIsbns(Patron patron) {
        return patron.getBorrowingHistory().stream().map(LendingRecord::getIsbn).collect(Collectors.toSet());
    }
}
