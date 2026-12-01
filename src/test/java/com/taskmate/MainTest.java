package com.taskmate;

import com.taskmate.model.Assignment;
import com.taskmate.model.IndividualAssignment;
import com.taskmate.repository.FileDataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void menuRetriesInvalidChoiceAndRunsCourseAssignmentSaveAndSearchWorkflow() throws Exception {
        String reminderDate = LocalDate.now().plusDays(3).toString();
        String input = "not-a-number\n"
                + "1\nCSC2105\nObject Oriented Programming\n"
                + "3\nCSC2105\nInheritance, Part 1\nDescription with \"quotes\", comma\n"
                + reminderDate + "\nAda Student\n"
                + "2\n"
                + "15\nCSC2105\nObject Oriented Programming - Updated\n"
                + "5\n17\n"
                + "16\nCSC2105\n"
                + "14\n8\nInheritance\n18\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Main.run(new Scanner(input), new PrintStream(output), temporaryDirectory);

        String console = output.toString();
        assertTrue(console.contains("Please enter a valid whole number."));
        assertTrue(console.contains("CSC2105 - Object Oriented Programming - Updated"));
        assertTrue(console.contains("Data saved."));
        assertTrue(console.contains("Individual Assignment"));
        assertTrue(console.contains("Overdue and upcoming deadlines (next 7 days)"));
        assertTrue(console.contains("Delete or move this course's assignments before deleting the course."));
        assertTrue(console.contains("Goodbye from TaskMate."));
        FileDataRepository.LoadResult result = new FileDataRepository(temporaryDirectory).load();
        assertEquals(1, result.courses().size());
        assertEquals("Object Oriented Programming - Updated", result.courses().get(0).getName());
        assertEquals(1, result.assignments().size());
        Assignment assignment = result.assignments().get(0);
        assertInstanceOf(IndividualAssignment.class, assignment);
        assertEquals("Description with \"quotes\", comma", assignment.getDescription());
        assertTrue(result.warnings().isEmpty());
    }

    @Test
    void menuCanDeleteAnUnusedCourse() throws Exception {
        String input = "1\nCSC1101\nProgramming\n"
                + "15\nCSC1101\nProgramming Fundamentals\n"
                + "16\nCSC1101\n"
                + "2\n18\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Main.run(new Scanner(input), new PrintStream(output), temporaryDirectory);

        assertTrue(output.toString().contains("Course renamed."));
        assertTrue(output.toString().contains("Course deleted."));
        assertTrue(output.toString().contains("No courses have been added."));
        assertTrue(new FileDataRepository(temporaryDirectory).load().courses().isEmpty());
    }

    @Test
    void eofDuringMenuSavesAndExitsCleanly() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Main.run(new Scanner(""), new PrintStream(output), temporaryDirectory);

        assertTrue(output.toString().contains("Input closed. Saving and exiting."));
        assertTrue(new FileDataRepository(temporaryDirectory).load().assignments().isEmpty());
    }
}
