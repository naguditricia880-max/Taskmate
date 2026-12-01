# TaskMate Presentation Outline

Suggested duration: 7–10 minutes, followed by questions.

## 1. Introduction

**Slide/demo point:** TaskMate – Student Assignment Management System, CSC2105, Uganda Christian University.

**Speaking notes:** “TaskMate is a Java console application for recording course assignments, tracking their deadlines and completion, and saving the records locally. I kept the interface simple so the OOP design is the focus.”

## 2. Problem statement and objectives

Explain that students may track work for several courses in informal notes, making it harder to locate pending work or update it. State the goals: courses, individual/group work, search/filter, state tracking, and persistence.

## 3. Features and demonstration

Demonstrate adding, viewing, renaming, and deleting an unused course; creating an individual assignment and a group assignment; viewing all and pending work; searching by title; filtering by course; viewing deadline reminders; marking work completed; editing/deleting; and exiting/reopening to show persistence. Try to delete a course that still has an assignment and show the integrity warning. Mention that dates use `YYYY-MM-DD` and generated IDs are used for later operations.

## 4. UML and class relationships

Show `docs/UML-class-diagram.puml` rendered in PlantUML or explain it from the source file. Point out the abstract `Assignment` parent, its two subclasses, the course association, and the tracker aggregation. One course can have zero or many assignments; every assignment belongs to one course.

## 5. Encapsulation and abstraction

Explain that fields are private and changes pass through validation methods. Collections are returned as immutable snapshots. `Assignment` abstracts common fields and operations, while callers use simple services instead of managing internal maps or CSV details.

## 6. Inheritance and reuse

Describe how the two subtype classes inherit common ID, title, description, deadline, course, status, and completion logic. Each adds only its own student/group fields. Mention the shallow hierarchy as a way to avoid an unnecessarily rigid inheritance design.

## 7. Polymorphism

Show that the tracker holds `Assignment` values of both concrete types. When the application invokes `displayDetails()`, Java selects the correct override at runtime. Common search and status listing work without special-case type checks.

## 8. Data integrity and persistence

Explain course-code and assignment-ID uniqueness, required-field checks, valid group sizes/dates, registered-course checks, guarded course deletion, the one-way idempotent completion operation, and the exclusive data-directory lock. Point out that CSV quoting preserves commas and quotation marks and invalid records are reported and skipped.

## 9. Testing

Open the test report and run `mvn clean test`. Highlight model, tracker, repository, input validation, and end-to-end menu tests. Only state the count and outcome shown by the actual report.

## 10. Conclusion

Summarize how TaskMate applies the five examination milestones in a working and maintainable program. Invite questions about the model, state validation, polymorphism, or persistence choices.
