# Layered Architecture and SOLID Design

This document describes the Phase 3 refactoring of the To-Do List application. The
refactoring changes the internal structure only; the user-visible behavior is protected
by the CLI characterization suite and the before/after comparison in
`docs/behavior-comparison.md`.

## 1. Layers and dependency direction

```text
com.payamdivsalar.todo
├── app/                         composition root
│   └── Main.java                creates repositories, hasher, services and ConsoleApp
│
├── ui/                          presentation layer (console)
│   ├── ConsoleApp.java          menu loop and routing only
│   ├── ConsoleIO.java           prompts, line/id parsing, error rendering, exit state
│   ├── AuthMenuHandler.java     US1–US3
│   ├── ListMenuHandler.java     US4–US6
│   ├── TaskMenuHandler.java     US7–US11
│   ├── OverdueMenuHandler.java  US12
│   ├── InputReader.java         UTF-8 line reader, EOF handling
│   └── Messages.java            Persian text and ErrorCode -> message mapping
│
├── service/                     application layer (use cases)
│   ├── AuthService.java         US1–US3
│   ├── ListService.java         US4–US6
│   ├── TaskService.java         US7–US11
│   ├── OverdueService.java      US12
│   ├── Session.java             authenticated User snapshot / login state
│   ├── Result.java              success value or ErrorCode
│   ├── ErrorCode.java           application error codes
│   └── repository/              application ports (interfaces + failure type)
│       ├── UserRepository.java
│       ├── TodoListRepository.java
│       └── DataAccessException.java
│
├── model/                       domain layer
│   ├── TodoList.java            aggregate root (including copy())
│   ├── Task.java, User.java     entities
│   ├── ListSummary.java, OverdueTask.java   read models
│   ├── *Id, *Name, *Title, DueDate, PasswordHash, Username  value objects
│   ├── Priority.java, TaskStatus.java        enumerations
│   ├── PasswordHasher.java      domain port for password hashing
│   └── ...                      JDK-only domain code
│
└── infrastructure/              adapters
    ├── InMemoryUserRepository.java
    ├── InMemoryTodoListRepository.java
    └── Pbkdf2PasswordHasher.java
```

Allowed dependencies:

| Layer | May depend on | Must not depend on |
|---|---|---|
| `ui` | `service`, `model` types returned by services | `infrastructure`, `service.repository` |
| `service` | `service.repository`, `model`, JDK (`Clock`) | `infrastructure`, `ui`, concrete repositories/hashers |
| `service.repository` | `model` | `infrastructure`, `ui`, concrete services |
| `model` | JDK only | every other application package |
| `infrastructure` | `service.repository`, `model` (including `PasswordHasher`) | `ui` |
| `app.Main` | all packages (only composition root naming concrete infrastructure) | — |

The CLI never imports a repository or calls one. Services never import
`infrastructure`, never construct a repository or hasher with `new`, and receive all
collaborators through constructors. `Main` is the only production class that names
`InMemoryUserRepository`, `InMemoryTodoListRepository` and `Pbkdf2PasswordHasher`.
The UI handlers (`AuthMenuHandler`, `ListMenuHandler`, `TaskMenuHandler`,
`OverdueMenuHandler`) are presentation-internal collaborators created by `ConsoleApp`;
they receive only application services and `ConsoleIO`, never infrastructure classes.

Dependency sketch:

```text
                    ┌─────────────────────┐
                    │       app.Main      │
                    └──┬───────┬───────┬──┘
                       │       │       │
                       ▼       ▼       ▼
                 ┌─────────┐ ┌─────────────┐ ┌──────────────────┐
                 │   ui    │▶│  service    │▶│ service.repository│
                 └────┬────┘ └──────┬──────┘ └────────▲─────────┘
                      │             │                 │ implements
                      ▼             ▼                 │
                 ┌─────────────────────────┐    ┌─────┴──────────────┐
                 │         model           │◀───│  infrastructure    │
                 └─────────────────────────┘    └────────────────────┘
```

## 2. User-story responsibilities

Every story has one presentation handler method, one application service method, and
repository calls through an interface. Domain objects enforce the business rules
listed in the Phase 1 design.

| Story | Presentation (`ui`) | Application (`service`) | Repository calls (`service.repository`) | Domain rules used |
|---|---|---|---|---|
| US1 Register | `AuthMenuHandler.register()` | `AuthService.register(rawUsername, rawPassword)` | `UserRepository.findByUsername`, `UserRepository.save` | `Username.of`, `PasswordHasher.hash`, `User` constructor |
| US2 Log in | `AuthMenuHandler.login()` | `AuthService.login(rawUsername, rawPassword)` | `UserRepository.findByUsername` | `Username.of`, `User.authenticate` |
| US3 Log out | `AuthMenuHandler.logout()` | `AuthService.logout()` | none | `Session.logout()` |
| US3-A1 protected op after logout | `ConsoleApp` shows guest menu; service still guards | every `ListService`/`TaskService`/`OverdueService` method checks `Session.isLoggedIn()` and returns `NOT_LOGGED_IN` | none | no data change |
| US4 Create list | `ListMenuHandler.createList()` | `ListService.createList(rawName)` | `TodoListRepository.findAllByOwner`, `TodoListRepository.save` | `ListName.of`, `TodoList` constructor, per-owner uniqueness |
| US5 View lists | `ListMenuHandler.viewLists()` | `ListService.getLists()` | `TodoListRepository.findAllByOwner` | `TodoList.countPendingTasks`, `ListSummary` |
| US6 Delete list | `ListMenuHandler.deleteList()` | `ListService.deleteList(listId)` | `TodoListRepository.findById`, `TodoListRepository.deleteById` | `TodoList.isOwnedBy`, `TodoList.isEmpty` |
| US7 Add task | `TaskMenuHandler.addTask()` | `TaskService.addTask(listId, rawTitle, rawPriority, rawDueDate)` | `TodoListRepository.findById`, `TodoListRepository.save` | `TaskTitle.of`, `Priority.parse`, `DueDate.parseNew`, `TodoList.addTask` |
| US8 View tasks | `TaskMenuHandler.viewTasks()` | `TaskService.getTasks(listId)` | `TodoListRepository.findById` | `TodoList.isOwnedBy`, `TodoList.getTasks` |
| US9 Edit task | `TaskMenuHandler.editTask()` | `TaskService.editTask(taskId, rawTitle, rawPriority, rawDueDate)` | `TodoListRepository.findAllByOwner`, `TodoListRepository.save` | `TodoList.findTask`, `Task.edit`, `TaskTitle.of`, `Priority.parse`, `DueDate.parseNew` |
| US10 Change status | `TaskMenuHandler.changeStatus()` | `TaskService.changeStatus(taskId, target)` | `TodoListRepository.findAllByOwner`, `TodoListRepository.save` | `TodoList.findTask`, `Task.changeStatus` |
| US11 Delete task | `TaskMenuHandler.deleteTask()` | `TaskService.deleteTask(taskId, confirmed)` | `TodoListRepository.findAllByOwner`, `TodoListRepository.save` | `TodoList.findTask`, `TodoList.removeTask` |
| US12 Overdue report | `OverdueMenuHandler.viewOverdue()` | `OverdueService.getOverdueTasks()` | `TodoListRepository.findAllByOwner` | `TodoList.findOverdueTasks`, `Task.isOverdue`, sort by `(dueDate, taskId)` |

Additional cross-cutting responsibilities:

- `ConsoleIO` prints all prompts/messages, parses numeric IDs, maps menu numbers to
  priority labels/status values, and remembers EOF so `ConsoleApp` prints the same
  closing message as before.
- `Messages.forError(ErrorCode)` is the single place mapping application error codes to
  Persian text, including `DATA_ACCESS_ERROR`.
- `ListService` and `TaskService` own their ID counters (`nextListId`, `nextTaskId`);
  counters advance only after a successful repository `save`. `AuthService` owns
  `nextUserId` with the same rule.
- `Session` stores the immutable authenticated `User` snapshot. This keeps the menu
  loop from looking up the repository on every iteration and prevents a repository
  failure from being mistaken for a logged-out session.

## 3. SOLID principles before and after

### S — Single Responsibility Principle

**Before**

- `service/TodoService.java` contained list CRUD (`createList`, `getLists`,
  `deleteList`), task CRUD (`addTask`, `getTasks`, `editTask`, `changeStatus`,
  `deleteTask`), overdue reporting (`getOverdueTasks`), ownership checks, ID
  generation and an in-memory `LinkedHashMap` store.
- `service/AuthService.java` combined registration/login rules, password hashing
  calls, ID generation and the user `Map`.
- `ui/ConsoleApp.java` (431 lines) combined the menu loop, every prompt workflow for
  US1–US12, parsing helpers and error rendering.
- `model/Pbkdf2PasswordHasher.java` mixed PBKDF2/JCA implementation details into the
  domain package.

**After**

- `ListService` has only list use cases (US4–US6); `TaskService` has only task use
  cases (US7–US11); `OverdueService` has only the overdue report (US12);
  `AuthService` has only authentication (US1–US3).
- `ListMenuHandler`, `TaskMenuHandler`, `OverdueMenuHandler` and `AuthMenuHandler`
  each handle only their stories. `ConsoleApp` only prints menus and routes choices;
  `ConsoleIO` handles console I/O/parsing; `Messages` owns Persian text.
- `InMemoryUserRepository` and `InMemoryTodoListRepository` handle only storage and
  defensive copying. `Pbkdf2PasswordHasher` lives in `infrastructure`.

### O — Open/Closed Principle

**Before**

- There was no way to represent a storage failure, so adding a data-access error
  would require editing every service and the UI error switch without an explicit
  error contract.
- Storage was fixed inside `TodoService`/`AuthService`; replacing it required editing
  the services themselves.

**After**

- Services depend on repository interfaces, so a new `UserRepository` or
  `TodoListRepository` implementation can be added without changing any service or
  UI class; the repository contract test suite defines what it must support.
- `ErrorCode.DATA_ACCESS_ERROR` plus `Messages.forError` and
  `ConsoleIO.printError` keep the new data-access error in the existing centralized
  mapping path; handlers only call `io.printError(result.error())`.
- New use-case workflows are added in the matching handler/service instead of growing
  one monolithic `TodoService`/`ConsoleApp` switch chain.

### L — Liskov Substitution Principle

**Before**

- There was no repository interface to substitute; services contained the only
  in-memory maps, so alternative storage could not be dropped in without rewriting
  the service.

**After**

- `UserRepository` and `TodoListRepository` have explicit contracts in Javadoc
  (preconditions, return values, side effects, exceptions). Any implementation must
  return `Optional.empty()`/empty list for missing data and throw
  `DataAccessException` only for storage failures.
- `RepositoryContract` in the test tree is a shared contract suite that every
  repository implementation must pass; `InMemoryRepositoryContractTest` runs it for
  the in-memory implementations. Tests also use `FailingUserRepository` and
  `FailingTodoListRepository` as substitutable doubles to prove services handle
  failures without confusing them with not-found/empty results.
- `PasswordHasher` remains the domain interface; `Pbkdf2PasswordHasher` in
  infrastructure is substitutable with test doubles such as `RecordingHasher`.

### I — Interface Segregation Principle

**Before**

- `TodoService` exposed all nine list/task/overdue methods in one type; the console
  depended on the whole surface.
- `ConsoleApp` depended on the complete `AuthService` and `TodoService` APIs.

**After**

- Presentation handlers depend only on the service they use:
  `ListMenuHandler` → `ListService` (3 methods), `TaskMenuHandler` → `TaskService`
  (5 methods), `OverdueMenuHandler` → `OverdueService` (1 method),
  `AuthMenuHandler` → `AuthService` (register/login/logout/currentUser).
- Repository interfaces are split by aggregate: `UserRepository` has
  `findByUsername`/`save`; `TodoListRepository` has `findById`/`findAllByOwner`/
  `save`/`deleteById`. Services do not receive methods for data they do not manage.

### D — Dependency Inversion Principle

**Before**

- `TodoService` owned `Map<ListId, TodoList>` directly; `AuthService` owned
  `Map<UserId, User>` directly; services generated IDs and stored aggregates.
- `ConsoleApp` directly accepted concrete services; `Main` constructed concrete
  `Pbkdf2PasswordHasher`.

**After**

- High-level services depend on abstractions owned by the application layer:
  `TodoListRepository`, `UserRepository`, `PasswordHasher`, `Clock`, `Session`.
- Low-level details (`InMemoryTodoListRepository`, `InMemoryUserRepository`,
  `Pbkdf2PasswordHasher`) implement domain/application ports and live in
  `infrastructure`.
- `Main` is the composition root and the only production place that creates
  concrete infrastructure (`InMemoryUserRepository`, `InMemoryTodoListRepository`,
  `Pbkdf2PasswordHasher`) and wires `Clock.systemDefaultZone()` and `Session`.
- `TaskService` and `OverdueService` receive `Clock` by constructor, so date behavior
  remains deterministic under fixed/movable clocks in tests.

## 4. Repository contracts

The complete parameter/precondition/return/side-effect/error documentation is in the
Javadoc of `service/repository/UserRepository.java` and
`service/repository/TodoListRepository.java`. Summary:

### `UserRepository`

- `Optional<User> findByUsername(Username username)`
  - Precondition: non-null trimmed `Username` (exact, case-sensitive lookup).
  - Returns: matching immutable `User`, or `Optional.empty()` when absent; never
    `null`.
  - Side effects: none.
  - Errors: `DataAccessException` if storage cannot be read; not reported as empty.
- `void save(User user)`
  - Precondition: non-null immutable `User`.
  - Side effects: inserts or replaces by `UserId`; unchanged if save fails.
  - Errors: `DataAccessException` on persistence failure.

### `TodoListRepository`

- `Optional<TodoList> findById(ListId id)`
  - Precondition: non-null id. Returns a deep copy of the aggregate and tasks, or
    `Optional.empty()` when absent; never `null`; no side effects.
  - Errors: `DataAccessException` on read failure.
- `List<TodoList> findAllByOwner(UserId ownerId)`
  - Precondition: non-null owner id. Returns a deep copy of only that owner's lists in
    repository insertion order, unmodifiable list, empty list if none; never `null`;
    no side effects.
  - Errors: `DataAccessException` on read failure.
- `void save(TodoList list)`
  - Precondition: non-null aggregate. Stores a deep copy; inserts or replaces by
    `ListId` together with all tasks. Changes to loaded copies persist only through
    this method; on failure the previous data remains unchanged.
  - Errors: `DataAccessException` on persistence failure.
- `void deleteById(ListId id)`
  - Precondition: non-null id. Removes the list if present, no-op if absent;
    unchanged if deletion fails.
  - Errors: `DataAccessException` on delete failure.

Repository failure contract tests:

- `RepositoryContract` (shared abstract suite) checks missing-data empty results,
  exact case-sensitive username behavior, replacement by id, deep-copy isolation,
  save-only persistence, owner filtering/order, delete/no-op behavior and null
  argument rejection.
- `DataAccessFailureTest` uses `FailingUserRepository` and
  `FailingTodoListRepository` to prove each service returns
  `ErrorCode.DATA_ACCESS_ERROR` for every repository operation, never
  `NOT_FOUND`/`INVALID_CREDENTIALS`/`USERNAME_TAKEN`/empty success, leaves data
  unchanged on failed saves, and does not consume list/task/user IDs after failure.
- `ConsoleAppDataAccessTest` proves the console prints the separate Persian
  `DATA_ACCESS_ERROR` message, keeps running, and exits cleanly without exposing the
  exception.

## 5. Design decisions and Phase 1 deviations

Phase 1 intentionally modeled only the domain and left services/repositories for
Phase 3. The following decisions document every addition or change relative to the
Phase 1 design (and the Phase 2 implementation where it differed):

1. **Added application layer and repository ports.** `AuthService`, `ListService`,
   `TaskService`, `OverdueService`, `Session`, `Result`, `ErrorCode`,
   `UserRepository`, `TodoListRepository` and `DataAccessException` are new Phase 3
   application-layer elements required by the layered-architecture mandate.
2. **Repository interfaces are in `service.repository`.** They are application-layer
   ports, not domain entities; this keeps `model` free of persistence concerns and
   follows the rule that interfaces belong to domain/application, never
   infrastructure. `service.repository` depends only on `model`.
3. **`Pbkdf2PasswordHasher` moved from `model` to `infrastructure`.** The domain
   keeps only the `PasswordHasher` interface (as in Phase 1). The PBKDF2/JCA
   implementation is now an infrastructure adapter.
4. **`Session` stores a `User` snapshot.** Phase 1 defined `Session` as application
   state, not a domain entity. It now holds the immutable authenticated `User` and
   exposes `currentUser()`/`currentUserId()`/`requireUserId()`/`login`/`logout`;
   this removes repository reads from the menu loop and avoids conflating data
   failures with logged-out state.
5. **Added `TodoList.copy()` to the aggregate.** Phase 1 signatures did not include a
   copy method. It is needed so `InMemoryTodoListRepository` and services can return
   isolated deep copies and persist changes only through `save`. No `ownerId` getter
   was added; ownership remains checked via `TodoList.isOwnedBy` so the aggregate
   contract stays unchanged.
6. **Split `TodoService` by cohesive use-case groups.** Phase 1 traceability named
   service responsibilities only generically. `ListService` owns US4–US6,
   `TaskService` owns US7–US11 and `OverdueService` owns US12; old `TodoService` was
   removed. `AuthService` keeps US1–US3.
7. **ID generation stays in application services.** `nextUserId`, `nextListId` and
   `nextTaskId` are service-local counters that increment only after a successful
   `save`. This preserves fresh-process IDs starting at 1 and ensures failed/rejected
   operations consume no ID. IDs are not stored or generated by repositories.
8. **Added data-access failure concept.** Phase 1/Phase 2 had no storage failure
   representation. Phase 3 adds `DataAccessException`,
   `ErrorCode.DATA_ACCESS_ERROR`, and the Persian
   `Messages.DATA_ACCESS_ERROR` message. Empty results remain `Optional.empty()` or
   empty lists; failures throw and are caught at the service boundary.
9. **Deep-copy and atomicity policy.** `InMemoryTodoListRepository` copies on every
   read and write; `UserRepository` can safely store immutable `User` instances
   directly. `TaskService` mutates only a loaded copy, calls `save`, and returns
   failure if saving throws, so a failed operation cannot leave storage
   half-changed.
10. **UI divided into routing, I/O and handlers.** `ConsoleApp` keeps menu
    rendering/routing only; `ConsoleIO` owns prompts/parsing/error output;
    `AuthMenuHandler`, `ListMenuHandler`, `TaskMenuHandler`, `OverdueMenuHandler`
    own their stories. Handlers are package-private presentation collaborators
    created by `ConsoleApp`; concrete infrastructure is still created only in
    `Main`.
11. **Error rendering centralized in `Messages.forError`.** This replaces the
    switch inside `ConsoleApp.printError`; the mapping and exact Persian strings are
    unchanged, with the new `DATA_ACCESS_ERROR` entry added.
12. **Behavior deliberately unchanged.** No command, prompt, validation order,
    sorting rule, ID sequence or message outside the new repository-failure path was
    changed. Existing tests kept their assertions (only imports/wiring/service
    receiver names changed), and characterization goldens plus before/after jar
    diffs confirm identical output.
