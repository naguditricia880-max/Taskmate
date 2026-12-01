package com.taskmate.repository;

import com.taskmate.model.Assignment;
import com.taskmate.model.AssignmentStatus;
import com.taskmate.model.Course;
import com.taskmate.model.GroupAssignment;
import com.taskmate.model.IndividualAssignment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class FileDataRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void missingFilesAreCreatedAndLoadAsEmpty() throws IOException {
        FileDataRepository repository = new FileDataRepository(temporaryDirectory.resolve("new-data"));

        FileDataRepository.LoadResult result = repository.load();

        assertTrue(result.courses().isEmpty());
        assertTrue(result.assignments().isEmpty());
        assertTrue(Files.exists(temporaryDirectory.resolve("new-data/courses.csv")));
        assertTrue(Files.exists(temporaryDirectory.resolve("new-data/assignments.csv")));
    }

    @Test
    void roundTripsTypesStatusDatesAssociationsAndCsvSpecialCharacters() throws IOException {
        FileDataRepository repository = new FileDataRepository(temporaryDirectory);
        Course course = new Course("CSC2105", "OOP, \"Advanced\"");
        IndividualAssignment individual = new IndividualAssignment("I-1", "Essay, \"Part 1\"",
                "line one\nline two, said \"hello\"", LocalDate.of(2030, 3, 4), course, "Ada, N.");
        individual.markCompleted();
        GroupAssignment group = new GroupAssignment("G-1", "Group work", "", LocalDate.of(2030, 4, 5),
                course, "Team \"A\"", 5);

        repository.save(List.of(course), List.of(individual, group));
        FileDataRepository.LoadResult result = repository.load();

        assertTrue(result.warnings().isEmpty());
        assertEquals(course, result.courses().get(0));
        assertEquals("OOP, \"Advanced\"", result.courses().get(0).getName());
        assertEquals(2, result.assignments().size());
        IndividualAssignment loadedIndividual = assertInstanceOf(IndividualAssignment.class, result.assignments().get(0));
        GroupAssignment loadedGroup = assertInstanceOf(GroupAssignment.class, result.assignments().get(1));
        assertEquals("line one\nline two, said \"hello\"", loadedIndividual.getDescription());
        assertEquals("Ada, N.", loadedIndividual.getResponsibleStudent());
        assertEquals(AssignmentStatus.COMPLETED, loadedIndividual.getStatus());
        assertEquals(LocalDate.of(2030, 3, 4), loadedIndividual.getDeadline());
        assertEquals("Team \"A\"", loadedGroup.getGroupName());
        assertEquals(5, loadedGroup.getGroupSize());
        assertEquals(result.courses().get(0), loadedGroup.getCourse());
    }

    @Test
    void skipsMalformedRecordsAndLoadsValidRecordsAfterThem() throws IOException {
        FileDataRepository repository = new FileDataRepository(temporaryDirectory);
        repository.load();
        Files.writeString(temporaryDirectory.resolve("courses.csv"),
                "code,name\nCSC2105,OOP\nINVALID\nCSC1101,Programming\n");
        Files.writeString(temporaryDirectory.resolve("assignments.csv"),
                "id,type,title,description,deadline,status,courseCode,student,groupName,groupSize\n"
                        + "bad,INDIVIDUAL,Title,,not-a-date,PENDING,CSC2105,Ada,,\n"
                        + "ok,GROUP,Project,,2030-01-02,PENDING,CSC1101,,Team,3\n");

        FileDataRepository.LoadResult result = repository.load();

        assertEquals(2, result.courses().size());
        assertEquals(1, result.assignments().size());
        assertEquals("ok", result.assignments().get(0).getId());
        assertInstanceOf(GroupAssignment.class, result.assignments().get(0));
        assertEquals(2, result.warnings().size());
    }

    @Test
    void applicationSessionLockRejectsAnotherWriterAndReleasesOnClose() throws IOException {
        FileDataRepository repository = new FileDataRepository(temporaryDirectory);

        try (FileDataRepository.SessionLock ignored = repository.acquireSessionLock()) {
            assertThrows(IOException.class,
                    () -> new FileDataRepository(temporaryDirectory).acquireSessionLock());
        }

        try (FileDataRepository.SessionLock ignored = repository.acquireSessionLock()) {
            assertNotNull(ignored);
        }
    }

    @Test
    void concurrentSavesAreSerializedWithoutMixingCourseAndAssignmentFiles() throws Exception {
        int writerCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<?>> writes = new ArrayList<>();
        try {
            for (int i = 0; i < writerCount; i++) {
                int writer = i;
                writes.add(executor.submit((Callable<Void>) () -> {
                    Course course = new Course("CSC" + writer, "Course " + writer);
                    Assignment assignment = new IndividualAssignment("A-" + writer, "Assignment " + writer,
                            "", LocalDate.of(2030, 1, 1), course, "Student " + writer);
                    new FileDataRepository(temporaryDirectory).save(List.of(course), List.of(assignment));
                    return null;
                }));
            }
            for (Future<?> write : writes) {
                write.get();
            }
        } finally {
            executor.shutdownNow();
        }

        FileDataRepository.LoadResult result = new FileDataRepository(temporaryDirectory).load();
        assertTrue(result.warnings().isEmpty());
        assertEquals(1, result.courses().size());
        assertEquals(1, result.assignments().size());
        assertEquals(result.courses().get(0).getCode(), result.assignments().get(0).getCourse().getCode());
    }
}
