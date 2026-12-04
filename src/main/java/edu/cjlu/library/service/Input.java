package edu.cjlu.library.service;

import java.util.Locale;

final class Input {
    private Input() {
    }

    static String id(String value, String label) {
        String normalized = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9][A-Z0-9_-]{0,31}")) {
            throw new LibraryException(label + " must use 1–32 letters, digits, hyphens or underscores.");
        }
        return normalized;
    }

    static String required(String value, String label, int maxLength) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isEmpty() || normalized.length() > maxLength) {
            throw new LibraryException(label + " must contain 1–" + maxLength + " characters.");
        }
        return normalized;
    }
}
