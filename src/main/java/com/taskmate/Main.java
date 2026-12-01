package com.taskmate;

import com.taskmate.model.Assignment;
import com.taskmate.model.Course;
import com.taskmate.model.GroupAssignment;
import com.taskmate.model.IndividualAssignment;
import com.taskmate.repository.FileDataRepository;
import com.taskmate.service.AssignmentService;
import com.taskmate.service.AssignmentTracker;
import com.taskmate.service.CourseService;
import com.taskmate.util.ConsoleInput;
import com.taskmate.util.InputValidator;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;

public final class Main {
    private final ConsoleInput input;
    private final PrintStream output;
    private final FileDataRepository repository;
    private final CourseService courseService = new CourseService();
    private final AssignmentTracker tracker = new AssignmentTracker();
    private final AssignmentService assignmentService = new AssignmentService(tracker, courseService);

    private Main(Scanner scanner, PrintStream output, Path dataDirectory) {
        this.output = output;
        input = new ConsoleInput(scanner, output);
        repository = new FileDataRepository(dataDirectory);
    }

    public static void main(String[] args) {
        Path dataDirectory = args.length > 0 ? Path.of(args[0]) : Path.of("data");
        run(new Scanner(System.in), System.out, dataDirectory);
    }

    public static void run(Scanner scanner, PrintStream output, Path dataDirectory) {
        Main application = new Main(scanner, output, dataDirectory);
        try (FileDataRepository.SessionLock ignored = application.repository.acquireSessionLock()) {
            if (!application.loadData()) {
                output.println("TaskMate stopped to avoid overwriting data that could not be loaded.");
                return;
            }
            application.menuLoop();
        } catch (IOException exception) {
            output.println("Unable to access TaskMate data: " + exception.getMessage());
        }
    }

    private boolean loadData() {
        try {
            FileDataRepository.LoadResult result = repository.load();
            result.courses().forEach(courseService::addCourse);
            result.assignments().forEach(tracker::addAssignment);
            result.warnings().forEach(output::println);
            return true;
        } catch (IOException | IllegalArgumentException exception) {
            output.println("Data loading error: " + exception.getMessage());
            return false;
        }
    }

    private void menuLoop() {
        while (true) {
            showMenu();
            int choice;
            try {
                choice = input.readInteger("Choose an option: ", 1, 18);
            } catch (IllegalStateException exception) {
                output.println("\nInput closed. Saving and exiting.");
                saveData();
                return;
            }
            if (choice == 18) {
                saveData();
                output.println("Goodbye from TaskMate.");
                return;
            }
            try {
                execute(choice);
            } catch (IllegalArgumentException exception) {
                output.println("Error: " + exception.getMessage());
            } catch (IOException exception) {
                output.println("File error: " + exception.getMessage());
            } catch (IllegalStateException exception) {
                output.println("\nInput closed. Saving and exiting.");
                saveData();
                return;
            }
            output.println();
        }
    }

    private void execute(int choice) throws IOException {
        switch (choice) {
            case 1 -> addCourse();
            case 2 -> viewCourses();
            case 3 -> addIndividualAssignment();
            case 4 -> addGroupAssignment();
            case 5 -> displayAssignments(tracker.getAllAssignments(), "All Assignments");
            case 6 -> displayAssignments(tracker.getPendingAssignments(), "Pending Assignments");
            case 7 -> displayAssignments(tracker.getCompletedAssignments(), "Completed Assignments");
            case 8 -> searchAssignments();
            case 9 -> filterByCourse();
            case 10 -> markCompleted();
            case 11 -> editAssignment();
            case 12 -> deleteAssignment();
            case 13 -> viewAssignmentDetails();
            case 14 -> saveData();
            case 15 -> renameCourse();
            case 16 -> deleteCourse();
            case 17 -> viewDeadlineReminders();
            default -> throw new IllegalArgumentException("Invalid menu choice.");
        }
    }

    private void addCourse() throws IOException {
        String code = input.readRequired("Course code: ", "Course code");
        String name = input.readRequired("Course name: ", "Course name");
        courseService.addCourse(new Course(code, name));
        saveData();
        output.println("Course added.");
    }

    private void viewCourses() {
        List<Course> courses = courseService.getAllCourses();
        if (courses.isEmpty()) {
            output.println("No courses have been added.");
            return;
        }
        output.println("\nCourses");
        courses.forEach(course -> output.println("- " + course));
    }

    private void addIndividualAssignment() throws IOException {
        Course course = askCourse();
        String title = input.readRequired("Assignment title: ", "Assignment title");
        String description = askDescription();
        LocalDate deadline = askDeadline();
        String student = input.readRequired("Responsible student: ", "Student name");
        assignmentService.addAssignment(new IndividualAssignment(newId(), title, description,
                deadline, course, student));
        saveData();
        output.println("Individual assignment added.");
    }

    private void addGroupAssignment() throws IOException {
        Course course = askCourse();
        String title = input.readRequired("Assignment title: ", "Assignment title");
        String description = askDescription();
        LocalDate deadline = askDeadline();
        String groupName = input.readRequired("Group name: ", "Group name");
        int groupSize = input.readInteger("Group size: ", 1, Integer.MAX_VALUE);
        assignmentService.addAssignment(new GroupAssignment(newId(), title, description,
                deadline, course, groupName, groupSize));
        saveData();
        output.println("Group assignment added.");
    }

    private void searchAssignments() {
        String query = input.readRequired("Search title: ", "Search text");
        displayAssignments(assignmentService.searchAssignments(query), "Search Results");
    }

    private void filterByCourse() {
        Course course = askCourse();
        displayAssignments(tracker.getAssignmentsByCourse(course), "Assignments for " + course);
    }

    private void markCompleted() throws IOException {
        String id = input.readRequired("Assignment ID: ", "Assignment ID");
        boolean changed = assignmentService.markCompleted(id);
        output.println(changed ? "Assignment marked completed." : "Assignment was already completed.");
        if (changed) {
            saveData();
        }
    }

    private void editAssignment() throws IOException {
        Assignment assignment = findAssignmentFromInput();
        String title = input.readRequired("New title: ", "Assignment title");
        String description = askDescription();
        LocalDate deadline = askDeadline();

        if (assignment instanceof IndividualAssignment individual) {
            String student = input.readRequired("Responsible student: ", "Student name");
            assignmentService.updateAssignment(assignment.getId(), title, description, deadline);
            individual.updateResponsibleStudent(student);
        } else if (assignment instanceof GroupAssignment group) {
            String groupName = input.readRequired("Group name: ", "Group name");
            int groupSize = input.readInteger("Group size: ", 1, Integer.MAX_VALUE);
            assignmentService.updateAssignment(assignment.getId(), title, description, deadline);
            group.updateGroupName(groupName);
            group.updateGroupSize(groupSize);
        } else {
            throw new IllegalArgumentException("Unsupported assignment type.");
        }
        saveData();
        output.println("Assignment updated.");
    }

    private void deleteAssignment() throws IOException {
        String id = input.readRequired("Assignment ID: ", "Assignment ID");
        if (assignmentService.removeAssignment(id)) {
            saveData();
            output.println("Assignment deleted.");
        } else {
            output.println("No assignment exists with that ID.");
        }
    }

    private void viewAssignmentDetails() {
        displayAssignments(List.of(findAssignmentFromInput()), "Assignment Details");
    }

    private void renameCourse() throws IOException {
        String code = input.readRequired("Course code to rename: ", "Course code");
        String name = input.readRequired("New course name: ", "Course name");
        assignmentService.renameCourse(code, name);
        saveData();
        output.println("Course renamed.");
    }

    private void deleteCourse() throws IOException {
        String code = input.readRequired("Course code to delete: ", "Course code");
        assignmentService.deleteCourse(code);
        saveData();
        output.println("Course deleted.");
    }

    private void viewDeadlineReminders() {
        displayAssignments(assignmentService.getDeadlineReminders(LocalDate.now(), 7),
                "Overdue and upcoming deadlines (next 7 days)");
    }

    private Assignment findAssignmentFromInput() {
        String id = input.readRequired("Assignment ID: ", "Assignment ID");
        Optional<Assignment> assignment = tracker.findById(id);
        return assignment.orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + id));
    }

    private Course askCourse() {
        if (courseService.getAllCourses().isEmpty()) {
            throw new IllegalArgumentException("Add a course before creating or filtering assignments.");
        }
        String code = input.readRequired("Course code: ", "Course code");
        return courseService.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + code));
    }

    private String askDescription() {
        String value = input.readLine("Description (press Enter for none): ");
        if (value == null) {
            throw new IllegalStateException("Input ended.");
        }
        return value;
    }

    private LocalDate askDeadline() {
        while (true) {
            String value = input.readRequired("Deadline (YYYY-MM-DD): ", "Deadline");
            try {
                return InputValidator.parseDate(value);
            } catch (IllegalArgumentException exception) {
                output.println(exception.getMessage());
            }
        }
    }

    private void displayAssignments(List<Assignment> assignments, String title) {
        output.println("\n" + title);
        if (assignments.isEmpty()) {
            output.println("No assignments found.");
            return;
        }
        for (Assignment assignment : assignments) {
            output.println("------------------------------------");
            output.println(assignment.displayDetails());
        }
        output.println("------------------------------------");
    }

    private void saveData() {
        try {
            repository.save(courseService.getAllCourses(), tracker.getAllAssignments());
            output.println("Data saved.");
        } catch (IOException exception) {
            output.println("Unable to save data: " + exception.getMessage());
        }
    }

    private static String newId() {
        return UUID.randomUUID().toString();
    }

    private void showMenu() {
        output.println("====================================");
        output.println("              TASKMATE");
        output.println(" Student Assignment Management");
        output.println("====================================");
        output.println("1. Add Course");
        output.println("2. View Courses");
        output.println("3. Add Individual Assignment");
        output.println("4. Add Group Assignment");
        output.println("5. View All Assignments");
        output.println("6. View Pending Assignments");
        output.println("7. View Completed Assignments");
        output.println("8. Search Assignments");
        output.println("9. Filter Assignments by Course");
        output.println("10. Mark Assignment as Completed");
        output.println("11. Edit Assignment");
        output.println("12. Delete Assignment");
        output.println("13. View Assignment Details");
        output.println("14. Save Data");
        output.println("15. Rename Course");
        output.println("16. Delete Course");
        output.println("17. Deadline Reminders");
        output.println("18. Exit");
    }
}
