package com.library.service;

import com.library.model.Book;
import com.library.model.Patron;
import com.library.recommendation.RecommendationStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/** Context of the recommendation Strategy pattern; the algorithm can be swapped at runtime. */
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private final PatronService patronService;
    private RecommendationStrategy strategy;

    public RecommendationService(PatronService patronService, RecommendationStrategy strategy) {
        this.patronService = Objects.requireNonNull(patronService);
        setStrategy(strategy);
    }

    public void setStrategy(RecommendationStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy);
    }

    public List<Book> recommend(String patronId, int limit) {
        Patron patron = patronService.getPatron(patronId);
        List<Book> books = strategy.recommend(patron, limit);
        log.info("{} recommendation(s) for patron {} using {}", books.size(), patronId,
                strategy.getClass().getSimpleName());
        return books;
    }
}
