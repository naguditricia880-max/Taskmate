package com.taskmate.service;

import com.taskmate.model.Course;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class CourseService {
    private final Map<String, Course> courses = new LinkedHashMap<>();

    public void addCourse(Course course) {
        Objects.requireNonNull(course, "Course must not be null.");
        String key = key(course.getCode());
        if (courses.containsKey(key)) {
            throw new IllegalArgumentException("Course code " + course.getCode() + " already exists.");
        }
        courses.put(key, course);
    }

    public Optional<Course> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(courses.get(key(code)));
    }

    public List<Course> getAllCourses() {
        return List.copyOf(courses.values());
    }

    Course renameCourse(String code, String newName) {
        Course course = findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + code));
        course.rename(newName);
        return course;
    }

    boolean removeCourse(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Course code must not be empty.");
        }
        return courses.remove(key(code)) != null;
    }

    public boolean contains(Course course) {
        return course != null && findByCode(course.getCode())
                .filter(registered -> registered.equals(course)
                        && registered.getName().equals(course.getName()))
                .isPresent();
    }

    private static String key(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
