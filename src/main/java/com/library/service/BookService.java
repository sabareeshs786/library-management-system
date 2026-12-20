package com.library.service;

import com.library.exception.EntityNotFoundException;
import com.library.exception.InvalidOperationException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.CopyStatus;
import com.library.repository.Repository;
import com.library.search.AuthorSearchStrategy;
import com.library.search.IsbnSearchStrategy;
import com.library.search.SearchStrategy;
import com.library.search.TitleSearchStrategy;
import com.library.util.Validation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Catalogue management: add, update, remove and search books. */
public class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final Repository<Book, String> bookRepository;
    private final Repository<BookCopy, String> copyRepository;

    public BookService(Repository<Book, String> bookRepository, Repository<BookCopy, String> copyRepository) {
        this.bookRepository = Objects.requireNonNull(bookRepository);
        this.copyRepository = Objects.requireNonNull(copyRepository);
    }

    public Book addBook(Book book) {
        Objects.requireNonNull(book, "book");
        if (bookRepository.existsById(book.getIsbn())) {
            throw new InvalidOperationException("A book with ISBN " + book.getIsbn() + " already exists");
        }
        bookRepository.save(book);
        log.info("Added book {}", book);
        return book;
    }

    /** Updates the given fields; {@code null} arguments leave the existing value unchanged. */
    public Book updateBook(String isbn, String title, String author, Integer publicationYear, String genre) {
        Book book = getBook(isbn);
        if (title != null) book.setTitle(title);
        if (author != null) book.setAuthor(author);
        if (publicationYear != null) book.setPublicationYear(publicationYear);
        if (genre != null) book.setGenre(genre);
        log.info("Updated book {}", book);
        return book;
    }

    /** Removes a book and all of its copies. Refused while any copy is out on loan or on hold. */
    public void removeBook(String isbn) {
        Book book = getBook(isbn);
        List<BookCopy> copies = copyRepository.findWhere(c -> c.getIsbn().equals(book.getIsbn()));
        if (copies.stream().anyMatch(c -> c.getStatus() != CopyStatus.AVAILABLE)) {
            log.warn("Refused to remove book {}: copies are borrowed or on hold", book.getIsbn());
            throw new InvalidOperationException("Cannot remove " + book.getIsbn() + " while copies are borrowed or on hold");
        }
        copies.forEach(c -> copyRepository.deleteById(c.getCopyId()));
        bookRepository.deleteById(book.getIsbn());
        log.info("Removed book {} and {} copies", book.getIsbn(), copies.size());
    }

    public Book getBook(String isbn) {
        return bookRepository.findById(Book.normalizeIsbn(isbn))
                .orElseThrow(() -> new EntityNotFoundException("Book", isbn));
    }

    public List<Book> getAllBooks() {
        return sorted(bookRepository.findAll());
    }

    public List<Book> search(SearchStrategy strategy, String query) {
        Objects.requireNonNull(strategy, "strategy");
        String q = Validation.requireText(query, "query");
        List<Book> result = sorted(bookRepository.findWhere(b -> strategy.matches(b, q)));
        log.debug("Search '{}' with {} returned {} result(s)", q, strategy.getClass().getSimpleName(), result.size());
        return result;
    }

    public List<Book> searchByTitle(String title) {
        return search(new TitleSearchStrategy(), title);
    }

    public List<Book> searchByAuthor(String author) {
        return search(new AuthorSearchStrategy(), author);
    }

    public List<Book> searchByIsbn(String isbn) {
        return search(new IsbnSearchStrategy(), isbn);
    }

    private static List<Book> sorted(List<Book> books) {
        return books.stream().sorted(Comparator.comparing(Book::getTitle)).toList();
    }
}
