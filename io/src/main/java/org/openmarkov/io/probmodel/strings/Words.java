/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel.strings;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The words that a file writes for the constants of an enumeration of core: one word for each constant, and maybe
 * other words that are read as a constant but no longer written.
 *
 * @param <E> the enumeration
 * @author Manuel Arias
 */
public final class Words<E extends Enum<E>> {

    private final Map<E, String> wordOf;
    private final Map<String, E> constantOf = new HashMap<>();

    /**
     * @param word     the word of each constant
     * @param alsoRead words that are read as a constant but not written
     * @throws IllegalArgumentException if a word names two constants
     */
    public Words(Class<E> type, Function<E, String> word, Map<String, E> alsoRead) {
        this.wordOf = new EnumMap<>(type);
        for (E constant : type.getEnumConstants()) {
            this.wordOf.put(constant, word.apply(constant));
            name(word.apply(constant), constant);
        }
        alsoRead.forEach(this::name);
    }

    /**
     * @param word the word of each constant
     * @throws IllegalArgumentException if a word names two constants
     */
    public Words(Class<E> type, Function<E, String> word) {
        this(type, word, Map.of());
    }

    private void name(String word, E constant) {
        E named = this.constantOf.putIfAbsent(word, constant);
        if (named != null) {
            throw new IllegalArgumentException("The word " + word + " names both " + named + " and " + constant);
        }
    }

    /** @return the word that a file writes for {@code constant} */
    public String of(E constant) {
        return this.wordOf.get(Objects.requireNonNull(constant));
    }

    /** @return the constant that {@code word} names, written exactly, if there is one */
    public Optional<E> constantOf(String word) {
        return Optional.ofNullable(this.constantOf.get(word));
    }

    /** @return the words that a file writes, in the order of the constants */
    public List<String> written() {
        return List.copyOf(this.wordOf.values());
    }

    /** @return all the words that are read: those written and those only read */
    public Set<String> read() {
        return Collections.unmodifiableSet(this.constantOf.keySet());
    }
}
