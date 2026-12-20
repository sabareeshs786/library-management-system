package com.library.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Storage abstraction. Services depend on this interface (Dependency Inversion), so the
 * in-memory implementation can be swapped for a database-backed one without touching them.
 */
public interface Repository<T, ID> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findWhere(Predicate<T> predicate);

    boolean existsById(ID id);

    boolean deleteById(ID id);
}
