# To-Do List

Command-line To-Do List application for the Software Design Principles individual
midterm (Phase 3, layered architecture and SOLID refactoring). It implements user
stories US1–US12 from the official requirements in Persian, uses in-memory storage
through repository abstractions, and follows the Phase 1 domain model in
`docs/design/Domain_Design_ToDoList.pdf` without changing user-visible behavior.

## Requirements

- JDK 17 or newer (`java -version`)
- Apache Maven 3.8 or newer (`mvn -version`)
- A terminal that can display UTF-8 text. On Windows, run `chcp 65001` before starting
  the application if Persian characters do not render correctly.

The application has no runtime dependencies beyond the JDK. JUnit 5 is used for tests
only. All data is kept in memory, so accounts, lists and tasks disappear when the
process exits.

## Build, test and run

Run these commands from the repository root.

```bash
mvn clean test
mvn package
java -jar target/todo.jar
```

- `mvn clean test` compiles the project and runs all JUnit 5 tests.
- `mvn package` builds the executable jar at `target/todo.jar` (and runs the tests as
  part of the Maven lifecycle).
- `java -jar target/todo.jar` starts the command-line application.

## Project structure

```text
.
├── pom.xml
├── README.md
├── docs/
│   ├── architecture.md          layers, SOLID before/after, repository contracts
│   ├── behavior-checklist.md    numbered scenarios with exact expected output
│   ├── behavior-comparison.md   characterization and before/after jar comparison
│   └── design/
│       └── Domain_Design_ToDoList.pdf
└── src/
    ├── main/java/com/payamdivsalar/todo/
    │   ├── app/Main.java            composition root (only place creating infrastructure)
    │   ├── model/                   domain entities, value objects, enums, PasswordHasher
    │   ├── service/                 use-case services, Session, Result, ErrorCode
    │   │   └── repository/          UserRepository, TodoListRepository, DataAccessException
    │   ├── ui/                      menus, handlers, ConsoleIO, messages, UTF-8 input
    │   └── infrastructure/          in-memory repositories and PBKDF2 hasher
    └── test/
        ├── java/com/payamdivsalar/todo/
        │   ├── characterization/    full CLI transcript tests with golden files
        │   ├── infrastructure/      shared repository contract test adapter
        │   ├── model/               value objects, entities, password hasher tests
        │   ├── service/             US1–US12 service and data-access failure tests
        │   │   └── repository/      RepositoryContract shared suite
        │   ├── testsupport/         failing repository test doubles
        │   └── ui/                  scripted console and data-access error tests
        └── resources/characterization/
            └── *.txt                golden CLI outputs for US1–US12
```

### Layered architecture

Dependencies point inward: `ui` → `service` → `service.repository`/`model`;
`infrastructure` implements the repository and hasher interfaces; `app.Main` wires
everything. Services receive repository interfaces, `PasswordHasher`, `Session` and
`Clock` through constructors and never create infrastructure objects. CLI handlers
call only application services and never access repositories. Repositories return
defensive copies, persist changes only through `save`, return
`Optional.empty()`/empty lists when nothing is found, and throw `DataAccessException`
on storage failure (reported as a separate Persian error without crashing). See
`docs/architecture.md` for the complete design, SOLID mapping and contracts.

## Using the menus

Every prompt is printed on its own line; enter the answer on the next line.

### Guest menu

```text
=== منوی مهمان ===
1) ثبت‌نام
2) ورود
0) خروج
```

- `1` registers a new account. Username and password are required; the username is
  trimmed and must be unique; the password must be at least 8 characters. A successful
  registration does not log you in automatically.
- `2` logs in with the correct username/password and opens the user menu.
- `0` exits the application.

### User menu

```text
=== منوی کاربر ===
1) ایجاد فهرست
2) مشاهده فهرست‌ها
3) حذف فهرست
4) افزودن کار
5) مشاهده کارهای فهرست
6) ویرایش کار
7) تغییر وضعیت کار
8) حذف کار
9) مشاهده کارهای عقب‌افتاده
10) خروج از حساب
0) خروج
```

- `1`–`3` manage the logged-in user's lists (delete works only for empty lists).
- `4`–`8` manage tasks. Priority is chosen by menu number: `1=کم`, `2=متوسط`,
  `3=زیاد`. Status is chosen by menu number: `1=انجام‌نشده`, `2=انجام‌شده`.
  Delete confirmation is `1=بله`, `2=خیر`.
- For the due date, enter `yyyy-MM-dd` (a real Gregorian date, today or later) or leave
  the line empty for no due date. When editing, an empty line keeps the current value
  and `-` removes the due date.
- `9` shows overdue tasks from all of the user's lists.
- `10` logs out and returns to the guest menu; protected operations require login again.
- `0` exits the application.

Invalid menu choices, letters where a number is expected, blank lines and end of input
are handled without crashing. End of input closes the application cleanly.

## Assumptions and design notes

- Usernames and list names are trimmed and compared case-sensitively.
- Character limits count Unicode code points: list name after trim is 1–40 code
  points, task title after trim is 1–80 code points, and a username only has to be
  non-blank after trimming. Duplicate task titles are allowed.
- Passwords are stored only as salted PBKDF2 hashes (`PBKDF2WithHmacSHA256`, random
  16-byte salt, 65,536 iterations by default). The raw password is never stored.
- List names are unique per user only; different users may use the same name.
- Task IDs are globally unique across all lists and increase numerically.
- Only pending tasks can be edited. Editing validates all new values before changing
  anything; if one value is invalid, nothing is applied. An unchanged past due date
  remains valid when only other fields are edited.
- A task is overdue only when it is pending and its due date is strictly before today.
  A task due today is not overdue. Overdue tasks are sorted by due date ascending,
  then by task ID ascending.
- Missing or foreign IDs produce `مورد یافت نشد`, and rejected operations change
  nothing.
- Repository storage failures are distinct from missing data: the console prints
  `خطا در دسترسی به داده‌ها. لطفاً دوباره تلاش کنید.` and returns to the menu
  without crashing.
- User-facing text is Persian; code, comments and documentation are English. Console
  input and output use UTF-8.

## Documentation

- `docs/architecture.md` — Phase 3 layered architecture, SOLID principles before/after,
  user-story responsibility table, repository contracts and design decisions.
- `docs/behavior-comparison.md` — characterization coverage and before/after jar
  comparison proving behavior preservation.
- `docs/behavior-checklist.md` — numbered scenarios with exact expected output for
  every user story.
- `docs/design/Domain_Design_ToDoList.pdf` — Phase 1 domain design.

## UML diagrams

PlantUML sources and rendered SVG diagrams are in [`docs/uml/`](docs/uml/), with a
combined PDF at [`docs/uml/UML_Diagrams.pdf`](docs/uml/UML_Diagrams.pdf). They cover
class, object, activity, component, deployment and sequence views of the layered
application.
