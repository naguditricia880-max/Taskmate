package com.taskmate.model;

import java.time.LocalDate;
import java.util.Objects;

public abstract class Assignment {
    private final String id;
    private String title;
    private String description;
    private LocalDate deadline;
    private AssignmentStatus status;
    private final Course course;

    protected Assignment(String id, String title, String description, LocalDate deadline,
                         AssignmentStatus status, Course course) {
        this.id = requireText(id, "Assignment ID");
        this.title = requireText(title, "Assignment title");
        this.description = Objects.requireNonNull(description, "Description must not be null.").trim();
        this.deadline = Objects.requireNonNull(deadline, "Deadline must not be null.");
        this.status = Objects.requireNonNull(status, "Assignment status must not be null.");
        this.course = Objects.requireNonNull(course, "Course must not be null.");
    }

    protected Assignment(String id, String title, String description, LocalDate deadline, Course course) {
        this(id, title, description, deadline, AssignmentStatus.PENDING, course);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
        return value.trim();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public Course getCourse() {
        return course;
    }

    public void updateTitle(String title) {
        this.title = requireText(title, "Assignment title");
    }

    public void updateDescription(String description) {
        this.description = Objects.requireNonNull(description, "Description must not be null.").trim();
    }

    public void updateDeadline(LocalDate deadline) {
        this.deadline = Objects.requireNonNull(deadline, "Deadline must not be null.");
    }

    public boolean markCompleted() {
        if (status == AssignmentStatus.COMPLETED) {
            return false;
        }
        status = AssignmentStatus.COMPLETED;
        return true;
    }

    public abstract String displayDetails();
}
