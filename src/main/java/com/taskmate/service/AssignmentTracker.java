package com.taskmate.service;

import com.taskmate.model.Assignment;
import com.taskmate.model.AssignmentStatus;
import com.taskmate.model.Course;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class AssignmentTracker {
    private final Map<String, Assignment> assignments = new LinkedHashMap<>();

    public void addAssignment(Assignment assignment) {
        Objects.requireNonNull(assignment, "Assignment must not be null.");
        if (assignments.containsKey(assignment.getId())) {
            throw new IllegalArgumentException("An assignment with ID " + assignment.getId() + " already exists.");
        }
        assignments.put(assignment.getId(), assignment);
    }

    public boolean removeAssignment(String id) {
        return assignments.remove(requireId(id)) != null;
    }

    public Optional<Assignment> findById(String id) {
        return Optional.ofNullable(assignments.get(requireId(id)));
    }

    public List<Assignment> searchAssignments(String title) {
        String query = Objects.requireNonNull(title, "Search text must not be null.")
                .trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            return List.of();
        }
        return assignments.values().stream()
                .filter(assignment -> assignment.getTitle().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public List<Assignment> getAllAssignments() {
        return List.copyOf(assignments.values());
    }

    public List<Assignment> getPendingAssignments() {
        return byStatus(AssignmentStatus.PENDING);
    }

    public List<Assignment> getCompletedAssignments() {
        return byStatus(AssignmentStatus.COMPLETED);
    }

    public List<Assignment> getAssignmentsByCourse(Course course) {
        Objects.requireNonNull(course, "Course must not be null.");
        return assignments.values().stream().filter(a -> a.getCourse().equals(course)).toList();
    }

    public List<Assignment> getDeadlineReminders(LocalDate today, int daysAhead) {
        Objects.requireNonNull(today, "Today must not be null.");
        if (daysAhead < 0) {
            throw new IllegalArgumentException("Reminder window must not be negative.");
        }
        LocalDate lastReminderDate = today.plusDays(daysAhead);
        return assignments.values().stream()
                .filter(assignment -> assignment.getStatus() == AssignmentStatus.PENDING)
                .filter(assignment -> !assignment.getDeadline().isAfter(lastReminderDate))
                .sorted(Comparator.comparing(Assignment::getDeadline))
                .toList();
    }

    public boolean markCompleted(String id) {
        return findById(id).orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + id))
                .markCompleted();
    }

    public boolean isEmpty() {
        return assignments.isEmpty();
    }

    private List<Assignment> byStatus(AssignmentStatus status) {
        List<Assignment> matching = new ArrayList<>();
        for (Assignment assignment : assignments.values()) {
            if (assignment.getStatus() == status) {
                matching.add(assignment);
            }
        }
        return List.copyOf(matching);
    }

    private static String requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Assignment ID must not be empty.");
        }
        return id.trim();
    }
}
