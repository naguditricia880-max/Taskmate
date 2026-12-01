package com.taskmate.service;

import com.taskmate.model.Assignment;
import com.taskmate.model.Course;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class AssignmentService {
    private final AssignmentTracker tracker;
    private final CourseService courseService;

    public AssignmentService(AssignmentTracker tracker, CourseService courseService) {
        this.tracker = Objects.requireNonNull(tracker);
        this.courseService = Objects.requireNonNull(courseService);
    }

    public void addAssignment(Assignment assignment) {
        Objects.requireNonNull(assignment, "Assignment must not be null.");
        if (!courseService.contains(assignment.getCourse())) {
            throw new IllegalArgumentException("Assignment course is not registered: "
                    + assignment.getCourse().getCode());
        }
        tracker.addAssignment(assignment);
    }

    public void updateAssignment(String id, String title, String description, LocalDate deadline) {
        Assignment assignment = tracker.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + id));
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Assignment title must not be empty.");
        }
        Objects.requireNonNull(description, "Description must not be null.");
        Objects.requireNonNull(deadline, "Deadline must not be null.");
        assignment.updateTitle(title);
        assignment.updateDescription(description);
        assignment.updateDeadline(deadline);
    }

    public boolean markCompleted(String id) {
        return tracker.markCompleted(id);
    }

    public boolean removeAssignment(String id) {
        return tracker.removeAssignment(id);
    }

    public List<Assignment> searchAssignments(String title) {
        return tracker.searchAssignments(title);
    }

    public void renameCourse(String code, String newName) {
        courseService.renameCourse(code, newName);
    }

    public void deleteCourse(String code) {
        Course course = courseService.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + code));
        if (!tracker.getAssignmentsByCourse(course).isEmpty()) {
            throw new IllegalArgumentException("Delete or move this course's assignments before deleting the course.");
        }
        courseService.removeCourse(code);
    }

    public List<Assignment> getDeadlineReminders(LocalDate today, int daysAhead) {
        return tracker.getDeadlineReminders(today, daysAhead);
    }
}
