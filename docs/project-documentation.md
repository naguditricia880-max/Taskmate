# TaskMate Project Documentation

## Cover page

**Project:** TaskMate – Student Assignment Management System  
**Course:** CSC2105 Object Oriented Programming  
**Institution:** Uganda Christian University  
**Language and tools:** Java 17+, Maven, JUnit 5  
**Project type:** Java console application

## 1. Project description

TaskMate is a local application that helps a student keep course and assignment information together. Assignments may be individual or group work. Each record includes a title, optional description, deadline, status, course, and the details specific to its assignment type.

## 2. Problem statement

Students can have assignments for several courses with different deadlines and collaborators. Keeping this information in informal notes makes it harder to find pending work, see what is complete, or update details consistently. TaskMate provides one small, searchable record of that information and saves it between application sessions.

## 3. Objectives

- Maintain course records with unique course codes.
- Create, view, search, filter, edit, complete, and delete assignments.
- Represent individual and group work using an extensible object-oriented model.
- Validate user and stored data.
- Persist application information locally without a database.
- Demonstrate the five CSC2105 examination milestones through code, tests, and UML.

## 4. Scope

The application is a local console program. It manages courses and assignments stored on the local filesystem. It does not provide logins, background notifications, networking, a graphical interface, or shared multi-user accounts. An exclusive file lock prevents two TaskMate processes from using the same data directory at the same time.

## 5. Requirements

### Functional

1. Add and list courses.
2. Rename courses and delete courses that have no assignments.
3. Create individual and group assignments for registered courses.
4. List all, pending, and completed assignments.
5. Search by assignment title and filter by course.
6. View details, edit, complete, and delete assignments.
7. Review overdue work and assignments due in the next seven days.
8. Load and save courses and assignments from CSV files.
9. Continue after invalid menu input and report malformed data records.

### Non-functional

- Use Java 17-compatible language features and standard Java libraries for runtime functionality.
- Keep classes focused and suitable for a second-year OOP student to explain.
- Validate before changing domain state.
- Do not expose mutable collection internals.
- Keep user data in local UTF-8 files and serialize access between application instances.

## 6. Assumptions

- Course codes identify courses and are unique without regard to letter case.
- Every assignment belongs to one course that is registered in the same application.
- A new assignment starts as `PENDING`; the supported transition is to `COMPLETED`.
- A description may be empty. Titles, IDs, course fields, and subclass-specific names may not.
- Assignment deadlines are valid calendar dates. The application does not prevent past dates.
- CSV files are kept in the selected data directory; the default is `data` under the current working directory.

## 7. System design and class descriptions

- **`Course`** stores a fixed course code and a validated, renameable course name. Equality is based on course code.
- **`Assignment`** is an abstract base class for common assignment fields and controlled updates. It owns the state transition and defines `displayDetails()`.
- **`IndividualAssignment`** adds the responsible student and formats individual work details.
- **`GroupAssignment`** adds a group name and positive member count.
- **`AssignmentStatus`** limits state values to `PENDING` and `COMPLETED`.
- **`AssignmentTracker`** manages assignments in insertion order. It exposes read-only snapshots and queries using the abstract `Assignment` type.
- **`CourseService`** manages courses, enforces case-insensitive code uniqueness, and performs controlled course name updates and removal.
- **`AssignmentService`** validates that an assignment refers to a registered course, prevents deletion of courses that still have assignments, and provides common operations.
- **`FileDataRepository`** loads and saves the two CSV files, restores the concrete assignment subtype, reports invalid rows while continuing with valid rows, and uses file locks to serialize I/O and reserve a data directory for one running TaskMate process.
- **`ConsoleInput`** centralizes safe line and integer input.
- **`InputValidator`** parses and validates reusable input values.
- **`Main`** coordinates the menu, services, persistence, and output.

## 8. UML, relationships, and multiplicity

The authoritative class diagram is `UML-class-diagram.puml`. `Assignment` is abstract, and the two concrete assignment classes inherit from it. A course is associated with zero or more assignments; each assignment refers to exactly one course. `AssignmentTracker` aggregates zero or more assignment objects, and `CourseService` aggregates its managed courses. `AssignmentService` uses the tracker and course service, while `Main` coordinates the application services and repository.

The course-to-assignment link is an association because an assignment refers to a course. The tracker/course service relationships are shown as aggregations because those manager objects hold collections of domain objects; assignment behavior and fields remain in the domain objects rather than being copied into a manager.

## 9. Encapsulation and abstraction

Fields are private. `Course` fields cannot change after construction. Assignment fields change through validated methods, and assignment status cannot be set arbitrarily. Tracker and service collection accessors return immutable snapshots rather than their mutable maps. The abstract `Assignment` class hides common implementation details while exposing a shared set of operations and requiring subclasses to implement `displayDetails()`.

## 10. Inheritance and code reuse

Inheritance lets a subclass reuse and specialize the state and behavior of a parent class. In TaskMate, `IndividualAssignment` and `GroupAssignment` extend `Assignment`. The parent supplies shared ID, title, description, deadline, status, course, update behavior, and completion behavior; subclasses add only their own data and presentation.

The main risk is an overly rigid or deeply nested hierarchy that couples unrelated concepts. TaskMate avoids that risk with a shallow hierarchy: both concrete types share only genuinely common assignment behavior. A future assignment type can extend `Assignment` and implement `displayDetails()` without changing tracker filtering and search logic.

## 11. Polymorphism

The tracker stores a `Map<String, Assignment>` and returns `List<Assignment>`. It therefore processes individual and group assignments through the same abstraction. Calls to `displayDetails()` dispatch to the actual object's implementation at runtime. The tracker does not need to inspect concrete types to list, search, or filter assignments.

## 12. Data integrity and validation

Constructors and controlled update methods reject blank required text, null deadlines/courses/status, and invalid group sizes. `CourseService` rejects duplicate codes and invalid names. The tracker rejects duplicate IDs. `AssignmentService` rejects assignments for unregistered courses and refuses to delete a course until its assignments have been deleted. Completion is idempotent and there is no operation that resets a completed assignment. Common edit values are validated before they are applied. Stored rows with invalid values, unknown types, duplicate IDs, or missing course references are skipped with a warning instead of aborting the entire load.

CSV text fields are quoted and embedded quotes are doubled. Records can safely contain commas, quotation marks, and line breaks. Save writes temporary files and replaces the data files after both new contents have been written. A process-level session lock prevents simultaneous TaskMate processes from loading stale copies and overwriting one another; a separate I/O lock serializes repository reads and writes.

## 13. Deadline reminders

Menu option 17 lists pending assignments whose deadlines are today or earlier, plus pending assignments due during the next seven days. Completed assignments are excluded. The reminder list is sorted by deadline. Reminders are shown on request while TaskMate is running; there are no background alerts while the application is closed.

## 14. Testing approach and results

JUnit 5 tests cover model validation and state changes; subtype behavior and polymorphism; tracker operations and immutable list snapshots; course uniqueness, rename/delete integrity and assignment-course relationships; CSV round trips, subclass restoration, malformed-row recovery and missing files; concurrent repository writes and exclusive application sessions; deadline reminders; console input retries; and end-to-end menu workflows. The executed test count and results are recorded in `test-report.md`.

## 15. Compile and run

Install Java 17+ and Maven 3.8+, then run from the project directory:

```text
mvn clean test
mvn package
java -jar target/taskmate-1.0.0.jar
```

The default data folder is `data`. A custom data directory can be passed as the first application argument. Menu option 14 saves manually; mutations and normal exit also save.

## 16. Limitations and future improvements

- The application remains single-user; the data lock prevents a second TaskMate process from opening the same data directory rather than merging concurrent user sessions.
- Reminders are displayed in the console on request, not sent as background notifications or messages.
- The console UI currently uses English prompts.

Possible future work includes configurable reminder windows, CSV export/import selection, and a graphical interface while preserving the domain model and service layer.

## 17. Conclusion

TaskMate demonstrates a practical application of Java OOP using an abstract model, encapsulated state, a small inheritance hierarchy, dynamic dispatch, validation, automated tests, and local persistence. Its scope is intentionally limited so that the design and implementation can be explained clearly in an examination presentation.
