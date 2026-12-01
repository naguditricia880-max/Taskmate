package com.taskmate.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class InputValidator {
    private InputValidator() {
    }

    public static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
        return value.trim();
    }

    public static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(requireText(value, "Date"));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format.", exception);
        }
    }

    public static int parsePositiveInteger(String value, String label) {
        try {
            int parsed = Integer.parseInt(requireText(value, label));
            if (parsed < 1) {
                throw new IllegalArgumentException(label + " must be greater than zero.");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(label + " must be a whole number.", exception);
        }
    }
}
