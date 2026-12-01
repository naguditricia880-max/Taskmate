package com.taskmate.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AssignmentTest {
    private final Course course = new Course("CSC2105", "Object Oriented Programming");

    @Test
    void createsIndividualAssignmentWithPendingStatus() {
        IndividualAssignment assignment = individual("A-1", "Inheritance", "Read chapter");

        assertEquals("A-1", assignment.getId());
        assertEquals("Inheritance", assignment.getTitle());
        assertEquals(course, assignment.getCourse());
        assertEquals(AssignmentStatus.PENDING, assignment.getStatus());
        assertEquals("Ada", assignment.getResponsibleStudent());
    }

    @Test
    void rejectsBlankIdAndTitleAndNullDeadlineOrCourse() {
        assertThrows(IllegalArgumentException.class,
                () -> new IndividualAssignment(" ", "title", "", LocalDate.now(), course, "Ada"));
        assertThrows(IllegalArgumentException.class,
                () -> new IndividualAssignment("A-2", " ", "", LocalDate.now(), course, "Ada"));
        assertThrows(NullPointerException.class,
                () -> new IndividualAssignment("A-3", "title", "", null, course, "Ada"));
        assertThrows(NullPointerException.class,
                () -> new IndividualAssignment("A-4", "title", "", LocalDate.now(), null, "Ada"));
        assertThrows(NullPointerException.class,
                () -> new IndividualAssignment("A-5", "title", "", LocalDate.now(),
                        null, course, "Ada"));
    }

    @Test
    void completionIsIdempotentAndDoesNotReverseState() {
        IndividualAssignment assignment = individual("A-6", "Title", "");

        assertTrue(assignment.markCompleted());
        assertFalse(assignment.markCompleted());
        assertEquals(AssignmentStatus.COMPLETED, assignment.getStatus());
    }

    @Test
    void updatesValidateBeforeChangingExistingValues() {
        IndividualAssignment assignment = individual("A-7", "Original", "Description");
        LocalDate originalDeadline = assignment.getDeadline();

        assertThrows(IllegalArgumentException.class, () -> assignment.updateTitle(" "));
        assertThrows(NullPointerException.class, () -> assignment.updateDeadline(null));
        assertEquals("Original", assignment.getTitle());
        assertEquals(originalDeadline, assignment.getDeadline());

        assignment.updateTitle("Updated");
        assignment.updateDescription(" Revised ");
        assignment.updateDeadline(LocalDate.of(2030, 1, 2));
        assertEquals("Updated", assignment.getTitle());
        assertEquals("Revised", assignment.getDescription());
        assertEquals(LocalDate.of(2030, 1, 2), assignment.getDeadline());
    }

    @Test
    void individualAndGroupDetailsUseDynamicDispatchAndValidateSpecificFields() {
        IndividualAssignment individual = individual("A-8", "Essay", "");
        GroupAssignment group = new GroupAssignment("A-9", "Presentation", "", LocalDate.now(),
                course, "Team One", 4);

        assertTrue(individual.displayDetails().contains("Individual Assignment"));
        assertTrue(individual.displayDetails().contains("Responsible student: Ada"));
        assertTrue(group.displayDetails().contains("Group Assignment"));
        assertTrue(group.displayDetails().contains("Team One (4 members)"));
        assertThrows(IllegalArgumentException.class, () ->
                new IndividualAssignment("A-10", "Title", "", LocalDate.now(), course, " "));
        assertThrows(IllegalArgumentException.class, () ->
                new GroupAssignment("A-11", "Title", "", LocalDate.now(), course, "", 3));
        assertThrows(IllegalArgumentException.class, () ->
                new GroupAssignment("A-12", "Title", "", LocalDate.now(), course, "Team", 0));
        assertThrows(IllegalArgumentException.class, () -> group.updateGroupSize(-1));
        assertEquals(4, group.getGroupSize());
    }

    private IndividualAssignment individual(String id, String title, String description) {
        return new IndividualAssignment(id, title, description, LocalDate.of(2030, 5, 1), course, "Ada");
    }
}
