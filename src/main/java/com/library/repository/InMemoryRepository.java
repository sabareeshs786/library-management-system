package com.library.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/** Thread-safe, map-backed {@link Repository}. The id is extracted from each entity by a function. */
public class InMemoryRepository<T, ID> implements Repository<T, ID> {

    private final Map<ID, T> store = new ConcurrentHashMap<>();
    private final Function<T, ID> idExtractor;

    public InMemoryRepository(Function<T, ID> idExtractor) {
        this.idExtractor = Objects.requireNonNull(idExtractor);
    }

    @Override
    public T save(T entity) {
        store.put(idExtractor.apply(Objects.requireNonNull(entity)), entity);
        return entity;
    }

    @Override
    public Optional<T> findById(ID id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<T> findWhere(Predicate<T> predicate) {
        return store.values().stream().filter(predicate).toList();
    }

    @Override
    public boolean existsById(ID id) {
        return id != null && store.containsKey(id);
    }

    @Override
    public boolean deleteById(ID id) {
        return id != null && store.remove(id) != null;
    }
}
