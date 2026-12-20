package com.library.util;

import java.util.concurrent.atomic.AtomicLong;

/** Thread-safe generator of human-readable, prefixed identifiers such as {@code P-0001}. */
public class IdGenerator {

    private final String prefix;
    private final AtomicLong counter = new AtomicLong();

    public IdGenerator(String prefix) {
        this.prefix = Validation.requireText(prefix, "prefix");
    }

    public String next() {
        return String.format("%s-%04d", prefix, counter.incrementAndGet());
    }
}
