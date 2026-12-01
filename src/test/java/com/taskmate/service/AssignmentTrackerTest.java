package com.taskmate.service;

import com.taskmate.model.Assignment;
import com.taskmate.model.AssignmentStatus;
import com.taskmate.model.Course;
import com.taskmate.model.GroupAssignment;
import com.taskmate.model.IndividualAssignment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AssignmentTrackerTest {
    private Course course;
    private Course otherCourse;
    private AssignmentTracker tracker;

    @BeforeEach
    void setUp() {
        course = new Course("CSC2105", "OOP");
        otherCourse = new Course("CSC1101", "Programming");
        tracker = new AssignmentTracker();
    }

    @Test
    void managesPolymorphicAssignmentCollectionAndReturnsDefensiveLists() {
        Assignment individual = new IndividualAssignment("I-1", "Inheritance", "", LocalDate.now(),
                course, "Ada");
        Assignment group = new GroupAssignment("G-1", "Group project", "", LocalDate.now(),
                otherCourse, "Team", 3);
        tracker.addAssignment(individual);
        tracker.addAssignment(group);

        List<Assignment> view = tracker.getAllAssignments();
        assertEquals(2, view.size());
        assertTrue(view.get(0).displayDetails().contains("Individual Assignment"));
        assertTrue(view.get(1).displayDetails().contains("Group Assignment"));
        assertThrows(UnsupportedOperationException.class, () -> view.add(individual));
        assertEquals(1, tracker.getAssignmentsByCourse(course).size());
    }

    @Test
    void findsSearchesFiltersCompletesAndRemovesAssignments() {
        IndividualAssignment pending = new IndividualAssignment("I-2", "Java inheritance", "",
                LocalDate.now(), course, "Ada");
        GroupAssignment completed = new GroupAssignment("G-2", "Java project", "", LocalDate.now(),
                course, "Team", 3);
        completed.markCompleted();
        tracker.addAssignment(pending);
        tracker.addAssignment(completed);

        assertEquals(pending, tracker.findById("I-2").orElseThrow());
        assertTrue(tracker.findById("missing").isEmpty());
        assertEquals(List.of(pending, completed), tracker.searchAssignments("JAVA"));
        assertEquals(List.of(pending), tracker.getPendingAssignments());
        assertTrue(tracker.markCompleted("I-2"));
        assertFalse(tracker.markCompleted("I-2"));
        assertEquals(2, tracker.getCompletedAssignments().size());
        assertTrue(tracker.removeAssignment("I-2"));
        assertFalse(tracker.removeAssignment("I-2"));
        assertEquals(1, tracker.getAllAssignments().size());
    }

    @Test
    void rejectsDuplicateIdsAndMissingCompletionTargets() {
        tracker.addAssignment(new IndividualAssignment("same", "Title", "", LocalDate.now(), course, "Ada"));

        assertThrows(IllegalArgumentException.class, () -> tracker.addAssignment(
                new IndividualAssignment("same", "Other title", "", LocalDate.now(), course, "Lee")));
        assertThrows(IllegalArgumentException.class, () -> tracker.markCompleted("absent"));
        assertEquals(AssignmentStatus.PENDING, tracker.getPendingAssignments().get(0).getStatus());
    }

    @Test
    void deadlineRemindersIncludeOverdueAndUpcomingPendingWorkInDateOrder() {
        LocalDate today = LocalDate.of(2030, 1, 10);
        IndividualAssignment overdue = new IndividualAssignment("old", "Overdue", "",
                today.minusDays(2), course, "Ada");
        IndividualAssignment dueSoon = new IndividualAssignment("soon", "Due soon", "",
                today.plusDays(7), course, "Ada");
        IndividualAssignment outsideWindow = new IndividualAssignment("later", "Later", "",
                today.plusDays(8), course, "Ada");
        IndividualAssignment completed = new IndividualAssignment("done", "Completed", "",
                today.plusDays(1), course, "Ada");
        completed.markCompleted();
        tracker.addAssignment(dueSoon);
        tracker.addAssignment(outsideWindow);
        tracker.addAssignment(completed);
        tracker.addAssignment(overdue);

        assertEquals(List.of(overdue, dueSoon), tracker.getDeadlineReminders(today, 7));
        assertThrows(IllegalArgumentException.class, () -> tracker.getDeadlineReminders(today, -1));
    }

    @Test
    void courseServiceRejectsDuplicateCodesWithoutCaseSensitivity() {
        CourseService service = new CourseService();
        service.addCourse(course);

        assertThrows(IllegalArgumentException.class,
                () -> service.addCourse(new Course("csc2105", "Different name")));
        assertTrue(service.contains(course));
        assertThrows(UnsupportedOperationException.class, () -> service.getAllCourses().clear());
    }

    @Test
    void assignmentServiceRequiresRegisteredCourseAndPreservesDataOnInvalidUpdate() {
        CourseService courses = new CourseService();
        AssignmentTracker assignments = new AssignmentTracker();
        AssignmentService service = new AssignmentService(assignments, courses);
        IndividualAssignment assignment = new IndividualAssignment("valid", "Original", "Text",
                LocalDate.of(2030, 1, 1), course, "Ada");

        assertThrows(IllegalArgumentException.class, () -> service.addAssignment(assignment));
        courses.addCourse(course);
        service.addAssignment(assignment);
        assertThrows(IllegalArgumentException.class,
                () -> service.updateAssignment("valid", " ", "Changed", LocalDate.of(2031, 1, 1)));
        assertEquals("Original", assignment.getTitle());
        assertEquals("Text", assignment.getDescription());
        assertEquals(LocalDate.of(2030, 1, 1), assignment.getDeadline());

        assertThrows(IllegalArgumentException.class, () -> service.addAssignment(
                new IndividualAssignment("spoofed", "Title", "", LocalDate.now(),
                        new Course("CSC2105", "Unregistered course name"), "Ada")));
        service.renameCourse("CSC2105", "OOP (renamed)");
        assertEquals("OOP (renamed)", assignment.getCourse().getName());
        assertThrows(IllegalArgumentException.class, () -> service.deleteCourse("CSC2105"));
        service.removeAssignment("valid");
        service.deleteCourse("CSC2105");
        assertTrue(courses.findByCode("CSC2105").isEmpty());
    }
}
