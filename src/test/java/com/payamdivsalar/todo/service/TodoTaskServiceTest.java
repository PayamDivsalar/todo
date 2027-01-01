package com.payamdivsalar.todo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.InMemoryTodoListRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.User;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TodoTaskServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);

    private Session session;
    private AuthService auth;
    private MutableClock clock;
    private ListService listService;
    private TaskService taskService;
    private OverdueService overdueService;

    @BeforeEach
    void setUp() {
        session = new Session();
        auth = new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1_000), session);
        clock = new MutableClock(TODAY);
        InMemoryTodoListRepository repository = new InMemoryTodoListRepository();
        listService = new ListService(repository, session);
        taskService = new TaskService(repository, session, clock);
        overdueService = new OverdueService(repository, session, clock);
        registerAndLogin("alice");
    }

    @Test
    void addTaskStartsPendingWithTrimmedFieldsAndOptionalDueDate() {
        long listId = createList("Work");

        Result<Task> withDue = taskService.addTask(listId, "  Buy milk  ", "متوسط", "2027-01-10");
        Result<Task> withoutDue = taskService.addTask(listId, "Call mom", "کم", "   ");

        assertTrue(withDue.isSuccess());
        Task first = withDue.value();
        assertEquals(1, first.getId().value());
        assertEquals("Buy milk", first.getTitle().value());
        assertEquals(Priority.MEDIUM, first.getPriority());
        assertEquals(TODAY, first.getDueDate().orElseThrow().value());
        assertEquals(TaskStatus.PENDING, first.getStatus());

        Task second = withoutDue.value();
        assertEquals(2, second.getId().value());
        assertTrue(second.getDueDate().isEmpty());
        assertEquals(Priority.LOW, second.getPriority());
    }

    @Test
    void addTaskAllowsDuplicateTitles() {
        long listId = createList("Work");

        assertTrue(taskService.addTask(listId, "Same title", "کم", "").isSuccess());
        assertTrue(taskService.addTask(listId, "Same title", "زیاد", "").isSuccess());
        assertEquals(2, taskService.getTasks(listId).value().size());
    }

    @Test
    void addTaskRejectsMissingOrForeignListAndDoesNotConsumeTaskId() {
        long aliceListId = createList("Alice list");

        assertEquals(ErrorCode.NOT_FOUND, taskService.addTask(999, "title", "کم", "").error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, taskService.addTask(aliceListId, "title", "کم", "").error());

        long bobListId = createList("Bob list");
        Result<Task> task = taskService.addTask(bobListId, "bob task", "کم", "");
        assertEquals(1, task.value().getId().value());
    }

    @Test
    void addTaskRejectsInvalidTitlePriorityAndDueDateWithoutChangingData() {
        long listId = createList("Work");

        assertEquals(ErrorCode.INVALID_TITLE, taskService.addTask(listId, "   ", "کم", "").error());
        assertEquals(ErrorCode.INVALID_TITLE, taskService.addTask(listId, "x".repeat(81), "کم", "").error());
        assertEquals(ErrorCode.INVALID_PRIORITY, taskService.addTask(listId, "title", "urgent", "").error());
        assertEquals(ErrorCode.INVALID_PRIORITY, taskService.addTask(listId, "title", "", "").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                taskService.addTask(listId, "title", "کم", "2027-01-09").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                taskService.addTask(listId, "title", "کم", "2027-02-30").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                taskService.addTask(listId, "title", "کم", "2027-1-1").error());
        assertTrue(taskService.getTasks(listId).value().isEmpty());

        Result<Task> valid = taskService.addTask(listId, "title", "کم", "2027-01-11");
        assertEquals(1, valid.value().getId().value());
        assertEquals(1, taskService.getTasks(listId).value().size());
    }

    @Test
    void taskIdsAreGloballyUniqueAndIncreasingAcrossLists() {
        long firstList = createList("One");
        long secondList = createList("Two");

        Task first = taskService.addTask(firstList, "a", "کم", "").value();
        Task second = taskService.addTask(secondList, "b", "کم", "").value();
        assertTrue(taskService.deleteTask(first.getId().value(), true).value());
        Task third = taskService.addTask(secondList, "c", "کم", "").value();

        assertEquals(1, first.getId().value());
        assertEquals(2, second.getId().value());
        assertEquals(3, third.getId().value());
    }

    @Test
    void viewTasksShowsOnlyOwnListTasksOrEmptyResultAndRejectsForeignList() {
        long listId = createList("Work");
        long otherListId = createList("Empty");
        taskService.addTask(listId, "one", "کم", "2027-01-12");

        Result<List<Task>> tasks = taskService.getTasks(listId);
        assertTrue(tasks.isSuccess());
        assertEquals(1, tasks.value().size());
        assertEquals("one", tasks.value().get(0).getTitle().value());
        assertTrue(taskService.getTasks(otherListId).value().isEmpty());
        assertEquals(ErrorCode.NOT_FOUND, taskService.getTasks(999).error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, taskService.getTasks(listId).error());
    }

    @Test
    void editTaskUpdatesAllFieldsTogetherAndAllowsDueDateRemoval() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "Old", "کم", "2027-01-15").value().getId().value();

        Result<Task> edited = taskService.editTask(taskId, "  New title  ", "زیاد", "2027-01-20");
        assertTrue(edited.isSuccess());
        assertEquals("New title", edited.value().getTitle().value());
        assertEquals(Priority.HIGH, edited.value().getPriority());
        assertEquals(LocalDate.of(2027, 1, 20), edited.value().getDueDate().orElseThrow().value());

        Result<Task> partial = taskService.editTask(taskId, "", "متوسط", "");
        assertTrue(partial.isSuccess());
        assertEquals("New title", partial.value().getTitle().value());
        assertEquals(Priority.MEDIUM, partial.value().getPriority());
        assertEquals(LocalDate.of(2027, 1, 20), partial.value().getDueDate().orElseThrow().value());

        Result<Task> removedDue = taskService.editTask(taskId, "", "", "-");
        assertTrue(removedDue.isSuccess());
        assertTrue(removedDue.value().getDueDate().isEmpty());
        assertEquals("New title", removedDue.value().getTitle().value());
        assertEquals(Priority.MEDIUM, removedDue.value().getPriority());
    }

    @Test
    void editTaskRejectsDoneTaskAndKeepsItUnchanged() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "Original", "کم", "2027-01-15").value().getId().value();
        taskService.changeStatus(taskId, TaskStatus.DONE);

        Result<Task> result = taskService.editTask(taskId, "Changed", "زیاد", "");

        assertEquals(ErrorCode.TASK_DONE, result.error());
        Task stored = taskService.getTasks(listId).value().get(0);
        assertEquals("Original", stored.getTitle().value());
        assertEquals(Priority.LOW, stored.getPriority());
        assertEquals(LocalDate.of(2027, 1, 15), stored.getDueDate().orElseThrow().value());
        assertEquals(TaskStatus.DONE, stored.getStatus());
    }

    @Test
    void editTaskAppliesNothingWhenAnyNewValueIsInvalid() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "Original", "کم", "2027-01-15").value().getId().value();

        assertEquals(ErrorCode.INVALID_TITLE,
                taskService.editTask(taskId, "x".repeat(81), "زیاد", "2027-01-20").error());
        assertEquals(ErrorCode.INVALID_PRIORITY,
                taskService.editTask(taskId, "Changed", "urgent", "2027-01-20").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                taskService.editTask(taskId, "Changed", "زیاد", "2027-01-09").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                taskService.editTask(taskId, "Changed", "زیاد", "2027-02-30").error());

        Task stored = taskService.getTasks(listId).value().get(0);
        assertEquals("Original", stored.getTitle().value());
        assertEquals(Priority.LOW, stored.getPriority());
        assertEquals(LocalDate.of(2027, 1, 15), stored.getDueDate().orElseThrow().value());
    }

    @Test
    void editTaskRejectsMissingAndForeignIds() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "Original", "کم", "").value().getId().value();
        assertEquals(ErrorCode.NOT_FOUND, taskService.editTask(999, "x", "کم", "").error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, taskService.editTask(taskId, "Changed", "زیاد", "").error());

        auth.logout();
        auth.login("alice", "secret123");
        Task stored = taskService.getTasks(listId).value().get(0);
        assertEquals("Original", stored.getTitle().value());
        assertEquals(Priority.LOW, stored.getPriority());
    }

    @Test
    void editedTaskMayKeepAnUnchangedPastDueDateWhileOtherFieldsChange() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "Original", "کم", "2027-01-10").value().getId().value();

        clock.setDate(LocalDate.of(2027, 1, 12));

        Result<Task> renamed = taskService.editTask(taskId, "Renamed", "", "");
        assertTrue(renamed.isSuccess());
        assertEquals("Renamed", renamed.value().getTitle().value());
        assertEquals(LocalDate.of(2027, 1, 10), renamed.value().getDueDate().orElseThrow().value());

        Result<Task> newPastDue = taskService.editTask(taskId, "", "", "2027-01-11");
        assertEquals(ErrorCode.INVALID_DUE_DATE, newPastDue.error());
        assertEquals("Renamed", taskService.getTasks(listId).value().get(0).getTitle().value());
        assertEquals(LocalDate.of(2027, 1, 10),
                taskService.getTasks(listId).value().get(0).getDueDate().orElseThrow().value());
    }

    @Test
    void changeStatusTogglesBothWaysAndPendingCountsStayCorrect() {
        long listId = createList("Work");
        long first = taskService.addTask(listId, "first", "کم", "").value().getId().value();
        taskService.addTask(listId, "second", "کم", "");

        assertTrue(taskService.changeStatus(first, TaskStatus.DONE).isSuccess());
        assertEquals(TaskStatus.DONE, taskService.getTasks(listId).value().get(0).getStatus());
        assertEquals(1, listService.getLists().value().get(0).pendingCount());

        assertTrue(taskService.changeStatus(first, TaskStatus.PENDING).isSuccess());
        assertEquals(TaskStatus.PENDING, taskService.getTasks(listId).value().get(0).getStatus());
        assertEquals(2, listService.getLists().value().get(0).pendingCount());
    }

    @Test
    void changeStatusRejectsSameStatusMissingTaskForeignTaskAndNullTarget() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "task", "کم", "").value().getId().value();

        assertEquals(ErrorCode.SAME_STATUS, taskService.changeStatus(taskId, TaskStatus.PENDING).error());
        assertEquals(ErrorCode.NOT_FOUND, taskService.changeStatus(999, TaskStatus.DONE).error());
        assertEquals(ErrorCode.INVALID_STATUS, taskService.changeStatus(taskId, null).error());
        taskService.changeStatus(taskId, TaskStatus.DONE);
        assertEquals(ErrorCode.SAME_STATUS, taskService.changeStatus(taskId, TaskStatus.DONE).error());
        assertEquals(0, listService.getLists().value().get(0).pendingCount());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, taskService.changeStatus(taskId, TaskStatus.PENDING).error());

        auth.logout();
        auth.login("alice", "secret123");
        assertEquals(TaskStatus.DONE, taskService.getTasks(listId).value().get(0).getStatus());
    }

    @Test
    void deleteTaskNeedsConfirmationAndWorksInBothStatuses() {
        long listId = createList("Work");
        long pendingId = taskService.addTask(listId, "pending", "کم", "").value().getId().value();

        Result<Boolean> cancelled = taskService.deleteTask(pendingId, false);
        assertTrue(cancelled.isSuccess());
        assertFalse(cancelled.value());
        assertEquals(1, taskService.getTasks(listId).value().size());

        Result<Boolean> deletedPending = taskService.deleteTask(pendingId, true);
        assertTrue(deletedPending.isSuccess());
        assertTrue(deletedPending.value());
        assertTrue(taskService.getTasks(listId).value().isEmpty());

        long doneId = taskService.addTask(listId, "done", "کم", "").value().getId().value();
        taskService.changeStatus(doneId, TaskStatus.DONE);
        assertFalse(taskService.deleteTask(doneId, false).value());
        assertEquals(1, taskService.getTasks(listId).value().size());
        assertTrue(taskService.deleteTask(doneId, true).value());
        assertTrue(taskService.getTasks(listId).value().isEmpty());
    }

    @Test
    void deleteTaskRejectsMissingAndForeignIdsAndKeepsForeignTask() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "task", "کم", "").value().getId().value();
        assertEquals(ErrorCode.NOT_FOUND, taskService.deleteTask(999, true).error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, taskService.deleteTask(taskId, true).error());
        assertEquals(ErrorCode.NOT_FOUND, taskService.deleteTask(taskId, false).error());

        auth.logout();
        auth.login("alice", "secret123");
        assertEquals(1, taskService.getTasks(listId).value().size());
    }

    @Test
    void overdueReportIncludesOwnPendingPastTasksSortedByDueThenIdWithListNames() {
        clock.setDate(LocalDate.of(2027, 1, 1));
        long alpha = createList("Alpha");
        long beta = createList("Beta");

        long oldId = taskService.addTask(alpha, "old", "زیاد", "2027-01-05").value().getId().value();
        long midBetaId = taskService.addTask(beta, "mid-beta", "کم", "2027-01-08").value().getId().value();
        long midAlphaId = taskService.addTask(alpha, "mid-alpha", "متوسط", "2027-01-08").value().getId().value();
        taskService.addTask(alpha, "due-today", "کم", "2027-01-10");
        taskService.addTask(beta, "future", "کم", "2027-01-12");
        taskService.addTask(alpha, "no-due", "کم", "");
        long doneId = taskService.addTask(beta, "done-old", "کم", "2027-01-02").value().getId().value();
        taskService.changeStatus(doneId, TaskStatus.DONE);

        clock.setDate(TODAY);

        Result<List<OverdueTask>> result = overdueService.getOverdueTasks();
        assertTrue(result.isSuccess());
        List<OverdueTask> overdue = result.value();
        assertEquals(3, overdue.size());
        assertEquals(List.of(oldId, midBetaId, midAlphaId),
                overdue.stream().map(item -> item.taskId().value()).toList());

        OverdueTask first = overdue.get(0);
        assertEquals("old", first.title().value());
        assertEquals(Priority.HIGH, first.priority());
        assertEquals(LocalDate.of(2027, 1, 5), first.dueDate().value());
        assertEquals(TaskStatus.PENDING, first.status());
        assertEquals("Alpha", first.listName().value());
        assertEquals("Beta", overdue.get(1).listName().value());
        assertEquals("Alpha", overdue.get(2).listName().value());
    }

    @Test
    void overdueReportReturnsEmptyForNoOverdueTasksAndExcludesOtherUsers() {
        long listId = createList("Work");
        taskService.addTask(listId, "future", "کم", "2027-01-11");

        Result<List<OverdueTask>> none = overdueService.getOverdueTasks();
        assertTrue(none.isSuccess());
        assertTrue(none.value().isEmpty());

        clock.setDate(LocalDate.of(2027, 1, 1));
        long overdueId = taskService.addTask(listId, "old", "کم", "2027-01-02").value().getId().value();
        clock.setDate(TODAY);
        assertEquals(1, overdueService.getOverdueTasks().value().size());
        assertEquals(overdueId, overdueService.getOverdueTasks().value().get(0).taskId().value());

        auth.logout();
        registerAndLogin("bob");
        assertTrue(overdueService.getOverdueTasks().value().isEmpty());
    }

    @Test
    void taskDueTodayIsNotOverdueUntilTheClockMovesPastIt() {
        long listId = createList("Work");
        long taskId = taskService.addTask(listId, "today", "کم", "2027-01-10").value().getId().value();

        assertTrue(overdueService.getOverdueTasks().value().isEmpty());

        clock.setDate(LocalDate.of(2027, 1, 11));
        List<OverdueTask> overdue = overdueService.getOverdueTasks().value();
        assertEquals(1, overdue.size());
        assertEquals(taskId, overdue.get(0).taskId().value());
    }

    private long createList(String name) {
        Result<TodoList> result = listService.createList(name);
        assertTrue(result.isSuccess());
        return result.value().getId().value();
    }

    private void registerAndLogin(String username) {
        Result<User> registered = auth.register(username, "secret123");
        assertTrue(registered.isSuccess());
        assertTrue(auth.login(username, "secret123").isSuccess());
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone = ZoneOffset.UTC;

        MutableClock(LocalDate date) {
            this.instant = date.atStartOfDay(zone).toInstant();
        }

        void setDate(LocalDate date) {
            this.instant = date.atStartOfDay(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId otherZone) {
            return Clock.fixed(instant, otherZone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
