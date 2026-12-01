package com.taskmate.model;

import java.time.LocalDate;
import java.util.Objects;

public final class IndividualAssignment extends Assignment {
    private String responsibleStudent;

    public IndividualAssignment(String id, String title, String description, LocalDate deadline,
                                Course course, String responsibleStudent) {
        super(id, title, description, deadline, course);
        this.responsibleStudent = requireStudent(responsibleStudent);
    }

    public IndividualAssignment(String id, String title, String description, LocalDate deadline,
                                AssignmentStatus status, Course course, String responsibleStudent) {
        super(id, title, description, deadline, status, course);
        this.responsibleStudent = requireStudent(responsibleStudent);
    }

    private static String requireStudent(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name must not be empty.");
        }
        return name.trim();
    }

    public String getResponsibleStudent() {
        return responsibleStudent;
    }

    public void updateResponsibleStudent(String name) {
        responsibleStudent = requireStudent(name);
    }

    @Override
    public String displayDetails() {
        return "Individual Assignment [" + getId() + "]\n"
                + "Title: " + getTitle() + "\n"
                + "Description: " + getDescription() + "\n"
                + "Course: " + getCourse() + "\n"
                + "Deadline: " + getDeadline() + "\n"
                + "Status: " + getStatus() + "\n"
                + "Responsible student: " + responsibleStudent;
    }
}
