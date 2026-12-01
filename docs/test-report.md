# TaskMate Test Report

## Execution record

**Command:** `mvn clean test`  
**Runtime:** Java 21.0.12 (project compiles with `--release 17`)  
**Maven:** 3.9.9  
**Result:** BUILD SUCCESS

| Test class | Tests | Failures | Errors |
|---|---:|---:|---:|
| `com.taskmate.MainTest` | 3 | 0 | 0 |
| `com.taskmate.model.AssignmentTest` | 5 | 0 | 0 |
| `com.taskmate.repository.FileDataRepositoryTest` | 5 | 0 | 0 |
| `com.taskmate.service.AssignmentTrackerTest` | 6 | 0 | 0 |
| `com.taskmate.util.ConsoleInputTest` | 2 | 0 | 0 |
| **Total** | **21** | **0** | **0** |

The same 21 tests also passed when `mvn package` ran its test phase.

## Coverage demonstrated

- Assignment construction, required-value validation, controlled updates, and idempotent completion.
- Individual/group-specific fields, validation, and subtype-specific `displayDetails()` output.
- Polymorphic storage and tracker search, find, status filtering, course filtering, removal, and duplicate-ID rejection.
- Registered-course validation, unique course codes, and preservation of assignment data after an invalid edit.
- CSV save/load round trip for assignment subclasses, statuses, deadlines, associations, commas, quotes, and embedded line breaks.
- Creation of missing data files and recovery past invalid records.
- Console retry after text and out-of-range menu input.
- End-to-end menu workflow for adding data, searching, viewing courses, and manually saving; separate end-to-end checks cover clean EOF handling.
- Course rename propagation, guarded course deletion, successful deletion of an unused course, and due-date reminder filtering.
- Serialization of simultaneous repository writes and rejection of a second application session using the same data directory.

The executable JAR was also launched with a temporary data directory; it exited normally and created both CSV files.
