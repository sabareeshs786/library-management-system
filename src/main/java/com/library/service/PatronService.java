package com.library.service;

import com.library.exception.EntityNotFoundException;
import com.library.exception.InvalidOperationException;
import com.library.factory.PatronFactory;
import com.library.model.LendingRecord;
import com.library.model.Patron;
import com.library.model.PatronType;
import com.library.repository.Repository;
import com.library.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/** Patron registration, profile updates and borrowing history. */
public class PatronService {

    private static final Logger log = LoggerFactory.getLogger(PatronService.class);

    private final Repository<Patron, String> patronRepository;
    private final IdGenerator patronIds = new IdGenerator("P");

    public PatronService(Repository<Patron, String> patronRepository) {
        this.patronRepository = Objects.requireNonNull(patronRepository);
    }

    public Patron registerPatron(PatronType type, String name, String email) {
        boolean emailTaken = !patronRepository.findWhere(p -> p.getEmail().equalsIgnoreCase(email.trim())).isEmpty();
        if (emailTaken) {
            throw new InvalidOperationException("A patron with email " + email + " already exists");
        }
        Patron patron = PatronFactory.create(type, patronIds.next(), name, email);
        patronRepository.save(patron);
        log.info("Registered patron {}", patron);
        return patron;
    }

    /** Updates name and/or email; {@code null} leaves the field unchanged. */
    public Patron updatePatron(String patronId, String name, String email) {
        Patron patron = getPatron(patronId);
        if (name != null) patron.setName(name);
        if (email != null) patron.setEmail(email);
        log.info("Updated patron {}", patron);
        return patron;
    }

    public Patron addPreferredGenre(String patronId, String genre) {
        Patron patron = getPatron(patronId);
        patron.addPreferredGenre(genre);
        return patron;
    }

    public Patron getPatron(String patronId) {
        return patronRepository.findById(patronId)
                .orElseThrow(() -> new EntityNotFoundException("Patron", patronId));
    }

    public List<Patron> getAllPatrons() {
        return patronRepository.findAll();
    }

    public List<LendingRecord> getBorrowingHistory(String patronId) {
        return getPatron(patronId).getBorrowingHistory();
    }
}
