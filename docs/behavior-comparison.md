# Before/After Behavior Comparison

Phase 3 is a refactoring: behavior must remain unchanged. This report records three
independent checks:

1. The CLI characterization suite compares complete console transcripts for US1–US12
   and alternative paths against golden files generated before any production change.
2. Executable jars built from tag `v0.1-initial` and from the refactored branch were
   run with the same scripted input; every output was byte-for-byte identical.
3. Existing service/model/UI tests kept every assertion unchanged; only imports,
   constructor wiring and service receiver names changed because of the refactoring.

The only intentionally new behavior is the required repository-failure path
(`ErrorCode.DATA_ACCESS_ERROR` handling), which did not exist in `v0.1-initial`; it is
covered by new tests described at the end.

## 1. Characterization tests

The characterization tests were added in commit `58deb5c`
(`test: add CLI characterization tests for all stories`) while production code was
still identical to `develop`/`v0.1-initial` (`5f83c5d`). They drive the real
`ConsoleApp` through scripted stdin with UTF-8 output and a fixed/movable `Clock`, and
compare the complete output with the golden file in
`src/test/resources/characterization/<scenario>.txt`.

Before = behavior captured by the golden files (production code at `5f83c5d`).
After = current `refactor/layered-architecture` production code.

| Story | Scenario and alternative paths | Characterization test/golden | Before | After | Result |
|---|---|---|---|---|---|
| US1 Register | trimmed success; blank required; password too short; duplicate after trimming; case-sensitive new user | `CliCharacterizationTest.us01RegisterAndAlternatives` → `us01_register.txt` | golden | matches golden | unchanged |
| US2 Log in | trimmed success; wrong password; unknown user; failed login stays guest | `us02LoginAndAlternatives` → `us02_login.txt` | golden | matches golden | unchanged |
| US3 Log out | logout to guest; failed login then successful re-login; guest menu restored | `us03LogoutAndRelogin` → `us03_logout.txt` | golden | matches golden | unchanged |
| US3-A1 | protected operations rejected without login | `TodoListServiceTest.operationsBeforeAnyLoginAreRejected`, `loggedOutOperationsAreRejectedAndDataRemains`, `DataAccessFailureTest` | pass | pass | unchanged assertions/behavior |
| US4 Create list | trimmed success; duplicate trimmed; empty; 41 code points rejected; 40 accepted; same name allowed for another user | `us04CreateListAndAlternatives` → `us04_create_list.txt` | golden | matches golden | unchanged |
| US5 View lists | empty list message; pending counts including zero; multiple lists; per-user isolation | `us05ViewListsAndEmptyList` → `us05_view_lists.txt` | golden | matches golden | unchanged |
| US6 Delete list | delete empty success; missing id; non-empty rejected; done task still blocks delete; successful delete then view; foreign list rejected | `us06DeleteListAndAlternatives` → `us06_delete_list.txt` | golden | matches golden | unchanged |
| US7 Add task | trimmed fields; due optional; duplicate title allowed; blank/81-char title; invalid priority; invalid/past/non-strict dates; missing/foreign list; rejected adds consume no task id; due today accepted | `us07AddTaskAndAlternatives` → `us07_add_task.txt` | golden | matches golden | unchanged |
| US8 View tasks | empty list message; task lines with and without due date; status labels; foreign/missing list rejected | `us08ViewTasksAndAlternatives` → `us08_view_tasks.txt` | golden | matches golden | unchanged |
| US9 Edit task | edit all fields; blank keeps; `-` removes due; invalid title/priority/due leaves data unchanged; done task rejected; foreign/missing rejected | `us09EditTaskAndAlternatives` → `us09_edit_task.txt` | golden | matches golden | unchanged |
| US9 past-due clock | unchanged past due date allowed when editing other fields; new past due date rejected after clock moves | `us09bEditKeepsUnchangedPastDueDateWithClock` → `us09b_edit_past_due_clock.txt` | golden | matches golden | unchanged |
| US10 Change status | pending→done and done→pending; same status; invalid status; missing/foreign task; statuses visible in task view | `us10ChangeStatusAndAlternatives` → `us10_change_status.txt` | golden | matches golden | unchanged |
| US11 Delete task | cancel (`2`) keeps task; invalid confirmation aborts; confirm (`1`) deletes pending or done; missing/foreign rejected; data unchanged after rejection | `us11DeleteTaskAndAlternatives` → `us11_delete_task.txt` | golden | matches golden | unchanged |
| US12 Overdue report | pending past due only; done excluded; due today/future/no due excluded; sorted by `(dueDate, taskId)`; tie by task id across lists; foreign user excluded; movable clock | `us12OverdueReportWithMovableClock` → `us12_overdue.txt` | golden | matches golden | unchanged |
| US12 empty/boundary | no overdue message; task due today not overdue; future/no-due not overdue | `us12bNoOverdueAndDueTodayNotOverdue` → `us12b_overdue_empty.txt` | golden | matches golden | unchanged |
| Cross-cutting | invalid menu; blank; non-numeric IDs; invalid priority/status/confirmation | `crossInvalidMenuAndIds` → `cross_invalid_menu_and_ids.txt` | golden | matches golden | unchanged |
| Cross-cutting EOF | immediate EOF; EOF at password prompt; EOF mid-operation | `crossEndOfInputImmediate`, `crossEndOfInputAtPassword`, `crossEndOfInputMidOperation` → `cross_eof_*.txt` | golden | matches golden | unchanged |
| Cross-cutting UTF-8 | Persian username, password, list, task and output | `crossPersianUtf8` → `cross_persian_utf8.txt` | golden | matches golden | unchanged |

All 19 characterization tests pass after every refactoring commit and after the final
`mvn clean test`.

## 2. Executable jar comparison

Artifacts:

- Old: `todo.jar` built with Maven from a separate detached git worktree at annotated
  tag `v0.1-initial` (commit `5f83c5d`).
- New: `todo.jar` built with Maven from `refactor/layered-architecture`.

Each script was piped to both jars through UTF-8 stdin. Exit code and stdout were
captured and compared byte-for-byte (SHA-256 of complete output). All seven scripts
produced identical output and exit code 0.

| Script | Coverage | Bytes | SHA-256 (old = new) | Old exit | New exit | Result |
|---|---|---|---|---|---|---|
| `01_auth` | register success/blank/short/duplicate; login wrong/unknown/success; logout; exit | 1892 | `d1cc4321d3362ccf0b9425cb4eae3a114b5a6a9f1b0fd79b6a6bff707208b57a` | 0 | 0 | byte-identical |
| `02_lists` | list create/duplicate/view/delete empty/missing/non-empty; add task then delete blocked; delete temp; view; exit | 6346 | `bcdbf15b63cdfc55807634dc54dd38072b1bfaeda33ef7adcb7b8a98b8969ff6` | 0 | 0 | byte-identical |
| `03_tasks` | add valid/invalid; view; edit all fields/remove due; status both ways/same; delete cancel/missing/confirm; view; exit | 11754 | `f60988179ebd36bd659daf8a131111f080f4f0f1ae8b3f60cf7d7df1980c10b5` | 0 | 0 | byte-identical |
| `04_overdue_empty` | due today and future tasks; overdue report empty; exit | 2785 | `ed9fd0647a8177363a368c7584cd134d79d8d8a484b4e5c4ad35abd7a08529c1` | 0 | 0 | byte-identical |
| `05_invalid_and_eof` | invalid menu, blank, non-numeric IDs across handlers; exit | 3916 | `47fcb010c2cde6d98ae075c03dda512ab930fd360ca30f1a5329af3d5e2a12de` | 0 | 0 | byte-identical |
| `06_eof_only` | immediate EOF | 150 | `b23becbba893d525d05174e99d7342fecd293821b150f6b3c1f548f4a75049ff` | 0 | 0 | byte-identical |
| `07_persian` | Persian UTF-8 registration, login, list, task, view, logout | 2473 | `4694a346d98703dc0e03497e019cefe178ccae3394a599a467d4ad790b267d3c` | 0 | 0 | byte-identical |

Clock-dependent cases that the real-clock jar cannot script (non-empty overdue tasks
because new due dates must be today or later, and keeping an unchanged past due date
during edit) are covered deterministically by the characterization tests using a
movable `Clock`; those goldens also passed unchanged before and after the
refactoring.

## 3. Existing test audit

Production-code refactoring changed test files only in the following ways:

- `model/EntitiesTest.java`, `model/PasswordHasherTest.java`,
  `service/AuthServiceTest.java`, `service/TodoListServiceTest.java`,
  `service/TodoTaskServiceTest.java`, `ui/ConsoleAppTest.java`: import
  `Pbkdf2PasswordHasher` from `infrastructure` instead of `model`; `AuthService`
  constructor receives an `InMemoryUserRepository`.
- `service/TodoListServiceTest.java`, `service/TodoTaskServiceTest.java`: wiring uses
  one shared `InMemoryTodoListRepository` with `ListService`, `TaskService` and
  `OverdueService`; calls previously made on monolithic `TodoService` now target the
  matching split service. Every assertion condition and expected value is unchanged.
- `ui/ConsoleAppTest.java` and `characterization/CliFixture.java`: fixture wiring
  creates the shared repository and split services and passes them to `ConsoleApp`.
  `ConsoleAppTest` assertions are unchanged.
- `AuthServiceTest`: constructor wiring only; assertions unchanged.

New tests added without modifying old assertions:

- `characterization/CliCharacterizationTest.java` and `CliFixture.java` + 19 golden
  files;
- `service/repository/RepositoryContract.java` +
  `infrastructure/InMemoryRepositoryContractTest.java` (11 shared contract tests);
- `service/DataAccessFailureTest.java` (8 tests) with
  `testsupport/FailingUserRepository` and `testsupport/FailingTodoListRepository`;
- `ui/ConsoleAppDataAccessTest.java` (2 tests).

Final `mvn clean test` result: 115 tests run, 0 failures, 0 errors, 0 skipped.

## 4. Intentional repository-failure behavior

`v0.1-initial` had only in-memory maps inside `AuthService`/`TodoService`, so a
storage failure could not be represented. Phase 3 requires:

- empty search results (`Optional.empty()` / empty list) to stay distinct from a data
  access failure;
- repository failures to surface as `ErrorCode.DATA_ACCESS_ERROR`;
- the CLI to print the separate Persian message
  `خطا در دسترسی به داده‌ها. لطفاً دوباره تلاش کنید.` without crashing and continue
  the menu loop.

`DataAccessFailureTest` proves every service repository call returns
`DATA_ACCESS_ERROR` on `DataAccessException`, never not-found/empty/invalid
credentials/taken username, leaves stored data unchanged on failed save, and consumes
no IDs after failure. `ConsoleAppDataAccessTest` proves the exact Persian message is
printed, no exception text leaks, the application remains in its menu loop and exits
cleanly. These are new required failure-path behaviors, not changes to normal
US1–US12 behavior.
