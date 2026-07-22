package com.blobai.capability.similarity;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Derives a canonical, comparable form of a capability name.
 *
 * <p>The canonical form lower-cases, strips accents and punctuation, removes
 * common filler words and de-duplicates tokens, then joins the remaining tokens
 * in sorted order. This makes cosmetic variations collapse to the same key while
 * genuinely different capabilities remain distinct. It is used both as the
 * per-tenant unique deduplication key and as the token source for similarity
 * scoring.
 */
public final class CapabilityNameNormalizer {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "the", "of", "to", "for", "with", "using", "in",
            "on", "via", "by", "into", "over", "plus");

    private CapabilityNameNormalizer() {
    }

    /** Ordered, de-duplicated set of meaningful lower-case tokens. */
    public static Set<String> tokenize(String name) {
        if (name == null || name.isBlank()) {
            return Set.of();
        }
        String cleaned = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();

        Set<String> tokens = new LinkedHashSet<>();
        for (String token : cleaned.split("\\s+")) {
            if (!token.isBlank() && !STOP_WORDS.contains(token)) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    /** Deterministic canonical string: meaningful tokens, sorted, space-joined. */
    public static String normalize(String name) {
        return tokenize(name).stream()
                .sorted()
                .reduce((a, b) -> a + " " + b)
                .orElse("");
    }

    /** Convenience for scoring: tokens as a sorted array. */
    public static String[] sortedTokens(String name) {
        return tokenize(name).stream().sorted().toArray(String[]::new);
    }

    static Set<String> tokenSet(String name) {
        return new LinkedHashSet<>(Arrays.asList(sortedTokens(name)));
    }
}
