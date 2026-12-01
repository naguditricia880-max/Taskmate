package com.taskmate.repository;

import com.taskmate.model.Assignment;
import com.taskmate.model.AssignmentStatus;
import com.taskmate.model.Course;
import com.taskmate.model.GroupAssignment;
import com.taskmate.model.IndividualAssignment;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class FileDataRepository {
    private static final String COURSE_HEADER = "code,name";
    private static final String ASSIGNMENT_HEADER =
            "id,type,title,description,deadline,status,courseCode,student,groupName,groupSize";
    private static final ConcurrentMap<Path, Object> JVM_LOCKS = new ConcurrentHashMap<>();

    private final Path coursesFile;
    private final Path assignmentsFile;
    private final Path ioLockFile;
    private final Path sessionLockFile;

    public FileDataRepository(Path dataDirectory) {
        Objects.requireNonNull(dataDirectory, "Data directory must not be null.");
        this.coursesFile = dataDirectory.resolve("courses.csv");
        this.assignmentsFile = dataDirectory.resolve("assignments.csv");
        this.ioLockFile = dataDirectory.resolve(".taskmate.io.lock");
        this.sessionLockFile = dataDirectory.resolve(".taskmate.session.lock");
    }

    public LoadResult load() throws IOException {
        return withFileLock(ioLockFile, this::loadUnlocked);
    }

    private LoadResult loadUnlocked() throws IOException {
        ensureFiles();
        List<String> warnings = new ArrayList<>();
        Map<String, Course> courses = new LinkedHashMap<>();
        for (List<String> row : readRows(coursesFile, COURSE_HEADER, warnings)) {
            try {
                requireSize(row, 2);
                Course course = new Course(row.get(0), row.get(1));
                if (courses.putIfAbsent(key(course.getCode()), course) != null) {
                    throw new IllegalArgumentException("duplicate course code");
                }
            } catch (RuntimeException exception) {
                warnings.add(recordWarning(coursesFile, row, exception));
            }
        }

        List<Assignment> assignments = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (List<String> row : readRows(assignmentsFile, ASSIGNMENT_HEADER, warnings)) {
            try {
                requireSize(row, 10);
                String id = row.get(0);
                if (ids.contains(id)) {
                    throw new IllegalArgumentException("duplicate assignment ID");
                }
                Course course = courses.get(key(row.get(6)));
                if (course == null) {
                    throw new IllegalArgumentException("referenced course does not exist");
                }
                LocalDate deadline = LocalDate.parse(row.get(4));
                AssignmentStatus status = AssignmentStatus.valueOf(row.get(5));
                Assignment assignment = switch (row.get(1)) {
                    case "INDIVIDUAL" -> new IndividualAssignment(id, row.get(2), row.get(3), deadline,
                            status, course, row.get(7));
                    case "GROUP" -> new GroupAssignment(id, row.get(2), row.get(3), deadline,
                            status, course, row.get(8), Integer.parseInt(row.get(9)));
                    default -> throw new IllegalArgumentException("unknown assignment type");
                };
                assignments.add(assignment);
                ids.add(id);
            } catch (RuntimeException exception) {
                warnings.add(recordWarning(assignmentsFile, row, exception));
            }
        }
        return new LoadResult(List.copyOf(courses.values()), List.copyOf(assignments), List.copyOf(warnings));
    }

    public void save(List<Course> courses, List<Assignment> assignments) throws IOException {
        Objects.requireNonNull(courses, "Courses must not be null.");
        Objects.requireNonNull(assignments, "Assignments must not be null.");
        withFileLock(ioLockFile, () -> {
            saveUnlocked(courses, assignments);
            return null;
        });
    }

    private void saveUnlocked(List<Course> courses, List<Assignment> assignments) throws IOException {
        ensureFiles();
        List<List<String>> courseRows = new ArrayList<>();
        for (Course course : courses) {
            courseRows.add(List.of(course.getCode(), course.getName()));
        }

        List<List<String>> assignmentRows = new ArrayList<>();
        for (Assignment assignment : assignments) {
            String type;
            String student = "";
            String groupName = "";
            String groupSize = "";
            if (assignment instanceof IndividualAssignment individual) {
                type = "INDIVIDUAL";
                student = individual.getResponsibleStudent();
            } else if (assignment instanceof GroupAssignment group) {
                type = "GROUP";
                groupName = group.getGroupName();
                groupSize = Integer.toString(group.getGroupSize());
            } else {
                throw new IllegalArgumentException("Unsupported assignment type: "
                        + assignment.getClass().getName());
            }
            assignmentRows.add(List.of(assignment.getId(), type, assignment.getTitle(),
                    assignment.getDescription(), assignment.getDeadline().toString(),
                    assignment.getStatus().name(), assignment.getCourse().getCode(),
                    student, groupName, groupSize));
        }

        Path courseTemp = temporaryPath(coursesFile);
        Path assignmentTemp = temporaryPath(assignmentsFile);
        try {
            writeRows(courseTemp, COURSE_HEADER, courseRows);
            writeRows(assignmentTemp, ASSIGNMENT_HEADER, assignmentRows);
            replace(courseTemp, coursesFile);
            replace(assignmentTemp, assignmentsFile);
        } finally {
            Files.deleteIfExists(courseTemp);
            Files.deleteIfExists(assignmentTemp);
        }
    }

    public SessionLock acquireSessionLock() throws IOException {
        Path lockPath = sessionLockFile.toAbsolutePath().normalize();
        Path directory = lockPath.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }
        FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            FileLock lock;
            try {
                lock = channel.tryLock();
            } catch (OverlappingFileLockException exception) {
                throw new IOException("Another TaskMate session is already using this data directory.", exception);
            }
            if (lock == null) {
                throw new IOException("Another TaskMate session is already using this data directory.");
            }
            return new SessionLock(channel, lock);
        } catch (IOException | RuntimeException exception) {
            try {
                channel.close();
            } catch (IOException closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }

    private static <T> T withFileLock(Path lockFile, IoOperation<T> operation) throws IOException {
        Path normalized = lockFile.toAbsolutePath().normalize();
        Path directory = normalized.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }
        Object jvmLock = JVM_LOCKS.computeIfAbsent(normalized, ignored -> new Object());
        synchronized (jvmLock) {
            try (FileChannel channel = FileChannel.open(normalized,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock lock = channel.lock()) {
                if (!lock.isValid()) {
                    throw new IOException("Unable to lock TaskMate data files.");
                }
                return operation.run();
            }
        }
    }

    private void ensureFiles() throws IOException {
        Path directory = coursesFile.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }
        createHeaderIfMissing(coursesFile, COURSE_HEADER);
        createHeaderIfMissing(assignmentsFile, ASSIGNMENT_HEADER);
    }

    private static void createHeaderIfMissing(Path file, String header) throws IOException {
        if (Files.notExists(file)) {
            Files.writeString(file, header + System.lineSeparator(), StandardCharsets.UTF_8);
        }
    }

    private static List<List<String>> readRows(Path file, String header, List<String> warnings) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        if (content.isBlank()) {
            return List.of();
        }
        List<List<String>> records;
        try {
            records = parseCsv(content);
        } catch (IllegalArgumentException exception) {
            warnings.add(file.getFileName() + ": malformed CSV near end of file; valid earlier records were loaded.");
            records = parseCompletePrefix(content);
        }
        List<List<String>> rows = new ArrayList<>();
        boolean first = true;
        for (List<String> record : records) {
            if (first) {
                first = false;
                if (!record.isEmpty() && record.get(0).startsWith("\uFEFF")) {
                    record.set(0, record.get(0).substring(1));
                }
                if (record.size() == 1 && record.get(0).isBlank()) {
                    continue;
                }
                if (record.size() >= 2 && String.join(",", record).equals(header)) {
                    continue;
                }
            }
            if (record.size() == 1 && record.get(0).isEmpty()) {
                continue;
            }
            rows.add(record);
        }
        return rows;
    }

    private static List<List<String>> parseCompletePrefix(String content) {
        List<List<String>> complete = new ArrayList<>();
        String[] lines = content.split("\\R", -1);
        StringBuilder prefix = new StringBuilder();
        for (String line : lines) {
            if (prefix.length() > 0) {
                prefix.append('\n');
            }
            prefix.append(line);
            try {
                List<List<String>> parsed = parseCsv(prefix.toString());
                if (!parsed.isEmpty()) {
                    complete.addAll(parsed);
                    prefix.setLength(0);
                }
            } catch (IllegalArgumentException ignored) {
                // Continue until the record can be parsed; any unfinished tail is skipped.
            }
        }
        return complete;
    }

    private static List<List<String>> parseCsv(String text) {
        List<List<String>> records = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean closedQuote = false;

        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (quoted) {
                if (current == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                        closedQuote = true;
                    }
                } else {
                    field.append(current);
                }
            } else if (current == ',' ) {
                row.add(field.toString());
                field.setLength(0);
                closedQuote = false;
            } else if (current == '\n' || current == '\r') {
                if (current == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                records.add(row);
                row = new ArrayList<>();
                closedQuote = false;
            } else if (current == '"' && field.length() == 0 && !closedQuote) {
                quoted = true;
            } else {
                if (closedQuote) {
                    if (!Character.isWhitespace(current)) {
                        throw new IllegalArgumentException("Unexpected character after quoted field.");
                    }
                } else {
                    field.append(current);
                }
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unclosed quoted field.");
        }
        if (field.length() > 0 || !row.isEmpty() || (text.length() > 0
                && text.charAt(text.length() - 1) != '\n' && text.charAt(text.length() - 1) != '\r')) {
            row.add(field.toString());
            records.add(row);
        }
        return records;
    }

    private static void writeRows(Path file, String header, List<List<String>> rows) throws IOException {
        StringBuilder output = new StringBuilder(header).append(System.lineSeparator());
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) {
                    output.append(',');
                }
                output.append(escape(row.get(i)));
            }
            output.append(System.lineSeparator());
        }
        Files.writeString(file, output, StandardCharsets.UTF_8);
    }

    private static String escape(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static Path temporaryPath(Path target) {
        return target.resolveSibling(target.getFileName() + ".tmp");
    }

    private static void replace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void requireSize(List<String> row, int expected) {
        if (row.size() != expected) {
            throw new IllegalArgumentException("expected " + expected + " columns but found " + row.size());
        }
    }

    private static String recordWarning(Path file, List<String> row, RuntimeException exception) {
        return file.getFileName() + ": skipped invalid record " + row + " (" + exception.getMessage() + ").";
    }

    private static String key(String value) {
        return value.trim().toUpperCase(java.util.Locale.ROOT);
    }

    @FunctionalInterface
    private interface IoOperation<T> {
        T run() throws IOException;
    }

    public static final class SessionLock implements AutoCloseable {
        private final FileChannel channel;
        private final FileLock lock;

        private SessionLock(FileChannel channel, FileLock lock) {
            this.channel = channel;
            this.lock = lock;
        }

        @Override
        public void close() throws IOException {
            IOException failure = null;
            try {
                lock.release();
            } catch (IOException exception) {
                failure = exception;
            }
            try {
                channel.close();
            } catch (IOException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
            if (failure != null) {
                throw failure;
            }
        }
    }

    public record LoadResult(List<Course> courses, List<Assignment> assignments, List<String> warnings) {
    }
}
