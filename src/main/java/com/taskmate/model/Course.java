package com.taskmate.model;

import java.util.Objects;

public final class Course {
    private final String code;
    private String name;

    public Course(String code, String name) {
        this.code = requireText(code, "Course code");
        this.name = requireText(name, "Course name");
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
        return value.trim();
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public void rename(String name) {
        this.name = requireText(name, "Course name");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Course course && code.equalsIgnoreCase(course.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code.toUpperCase(java.util.Locale.ROOT));
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
