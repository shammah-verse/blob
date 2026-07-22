package com.blobai.common.util;

import java.text.Normalizer;
import java.util.Locale;

/** Utilities for deriving URL-friendly slugs from free-text names. */
public final class SlugUtils {

    private SlugUtils() {
    }

    /**
     * Produces a lower-cased, hyphenated, ASCII-only slug. Accents are stripped
     * and any run of non-alphanumeric characters collapses to a single hyphen.
     */
    public static String toSlug(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+)|(-+$)", "");
    }
}
