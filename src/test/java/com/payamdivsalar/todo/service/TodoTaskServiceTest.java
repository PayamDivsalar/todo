package com.payamdivsalar.todo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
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
    private TodoService todo;

    @BeforeEach
    void setUp() {
        session = new Session();
        auth = new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1_000), session);
        clock = new MutableClock(TODAY);
        todo = new TodoService(session, clock);
        registerAndLogin("alice");
    }

    @Test
    void addTaskStartsPendingWithTrimmedFieldsAndOptionalDueDate() {
        long listId = createList("Work");

        Result<Task> withDue = todo.addTask(listId, "  Buy milk  ", "متوسط", "2027-01-10");
        Result<Task> withoutDue = todo.addTask(listId, "Call mom", "کم", "   ");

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

        assertTrue(todo.addTask(listId, "Same title", "کم", "").isSuccess());
        assertTrue(todo.addTask(listId, "Same title", "زیاد", "").isSuccess());
        assertEquals(2, todo.getTasks(listId).value().size());
    }

    @Test
    void addTaskRejectsMissingOrForeignListAndDoesNotConsumeTaskId() {
        long aliceListId = createList("Alice list");

        assertEquals(ErrorCode.NOT_FOUND, todo.addTask(999, "title", "کم", "").error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, todo.addTask(aliceListId, "title", "کم", "").error());

        long bobListId = createList("Bob list");
        Result<Task> task = todo.addTask(bobListId, "bob task", "کم", "");
        assertEquals(1, task.value().getId().value());
    }

    @Test
    void addTaskRejectsInvalidTitlePriorityAndDueDateWithoutChangingData() {
        long listId = createList("Work");

        assertEquals(ErrorCode.INVALID_TITLE, todo.addTask(listId, "   ", "کم", "").error());
        assertEquals(ErrorCode.INVALID_TITLE, todo.addTask(listId, "x".repeat(81), "کم", "").error());
        assertEquals(ErrorCode.INVALID_PRIORITY, todo.addTask(listId, "title", "urgent", "").error());
        assertEquals(ErrorCode.INVALID_PRIORITY, todo.addTask(listId, "title", "", "").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                todo.addTask(listId, "title", "کم", "2027-01-09").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                todo.addTask(listId, "title", "کم", "2027-02-30").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                todo.addTask(listId, "title", "کم", "2027-1-1").error());
        assertTrue(todo.getTasks(listId).value().isEmpty());

        Result<Task> valid = todo.addTask(listId, "title", "کم", "2027-01-11");
        assertEquals(1, valid.value().getId().value());
        assertEquals(1, todo.getTasks(listId).value().size());
    }

    @Test
    void taskIdsAreGloballyUniqueAndIncreasingAcrossLists() {
        long firstList = createList("One");
        long secondList = createList("Two");

        Task first = todo.addTask(firstList, "a", "کم", "").value();
        Task second = todo.addTask(secondList, "b", "کم", "").value();
        assertTrue(todo.deleteTask(first.getId().value(), true).value());
        Task third = todo.addTask(secondList, "c", "کم", "").value();

        assertEquals(1, first.getId().value());
        assertEquals(2, second.getId().value());
        assertEquals(3, third.getId().value());
    }

    @Test
    void viewTasksShowsOnlyOwnListTasksOrEmptyResultAndRejectsForeignList() {
        long listId = createList("Work");
        long otherListId = createList("Empty");
        todo.addTask(listId, "one", "کم", "2027-01-12");

        Result<List<Task>> tasks = todo.getTasks(listId);
        assertTrue(tasks.isSuccess());
        assertEquals(1, tasks.value().size());
        assertEquals("one", tasks.value().get(0).getTitle().value());
        assertTrue(todo.getTasks(otherListId).value().isEmpty());
        assertEquals(ErrorCode.NOT_FOUND, todo.getTasks(999).error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, todo.getTasks(listId).error());
    }

    @Test
    void editTaskUpdatesAllFieldsTogetherAndAllowsDueDateRemoval() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "Old", "کم", "2027-01-15").value().getId().value();

        Result<Task> edited = todo.editTask(taskId, "  New title  ", "زیاد", "2027-01-20");
        assertTrue(edited.isSuccess());
        assertEquals("New title", edited.value().getTitle().value());
        assertEquals(Priority.HIGH, edited.value().getPriority());
        assertEquals(LocalDate.of(2027, 1, 20), edited.value().getDueDate().orElseThrow().value());

        Result<Task> partial = todo.editTask(taskId, "", "متوسط", "");
        assertTrue(partial.isSuccess());
        assertEquals("New title", partial.value().getTitle().value());
        assertEquals(Priority.MEDIUM, partial.value().getPriority());
        assertEquals(LocalDate.of(2027, 1, 20), partial.value().getDueDate().orElseThrow().value());

        Result<Task> removedDue = todo.editTask(taskId, "", "", "-");
        assertTrue(removedDue.isSuccess());
        assertTrue(removedDue.value().getDueDate().isEmpty());
        assertEquals("New title", removedDue.value().getTitle().value());
        assertEquals(Priority.MEDIUM, removedDue.value().getPriority());
    }

    @Test
    void editTaskRejectsDoneTaskAndKeepsItUnchanged() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "Original", "کم", "2027-01-15").value().getId().value();
        todo.changeStatus(taskId, TaskStatus.DONE);

        Result<Task> result = todo.editTask(taskId, "Changed", "زیاد", "");

        assertEquals(ErrorCode.TASK_DONE, result.error());
        Task stored = todo.getTasks(listId).value().get(0);
        assertEquals("Original", stored.getTitle().value());
        assertEquals(Priority.LOW, stored.getPriority());
        assertEquals(LocalDate.of(2027, 1, 15), stored.getDueDate().orElseThrow().value());
        assertEquals(TaskStatus.DONE, stored.getStatus());
    }

    @Test
    void editTaskAppliesNothingWhenAnyNewValueIsInvalid() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "Original", "کم", "2027-01-15").value().getId().value();

        assertEquals(ErrorCode.INVALID_TITLE,
                todo.editTask(taskId, "x".repeat(81), "زیاد", "2027-01-20").error());
        assertEquals(ErrorCode.INVALID_PRIORITY,
                todo.editTask(taskId, "Changed", "urgent", "2027-01-20").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                todo.editTask(taskId, "Changed", "زیاد", "2027-01-09").error());
        assertEquals(ErrorCode.INVALID_DUE_DATE,
                todo.editTask(taskId, "Changed", "زیاد", "2027-02-30").error());

        Task stored = todo.getTasks(listId).value().get(0);
        assertEquals("Original", stored.getTitle().value());
        assertEquals(Priority.LOW, stored.getPriority());
        assertEquals(LocalDate.of(2027, 1, 15), stored.getDueDate().orElseThrow().value());
    }

    @Test
    void editTaskRejectsMissingAndForeignIds() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "Original", "کم", "").value().getId().value();
        assertEquals(ErrorCode.NOT_FOUND, todo.editTask(999, "x", "کم", "").error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, todo.editTask(taskId, "Changed", "زیاد", "").error());

        auth.logout();
        auth.login("alice", "secret123");
        Task stored = todo.getTasks(listId).value().get(0);
        assertEquals("Original", stored.getTitle().value());
        assertEquals(Priority.LOW, stored.getPriority());
    }

    @Test
    void editedTaskMayKeepAnUnchangedPastDueDateWhileOtherFieldsChange() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "Original", "کم", "2027-01-10").value().getId().value();

        clock.setDate(LocalDate.of(2027, 1, 12));

        Result<Task> renamed = todo.editTask(taskId, "Renamed", "", "");
        assertTrue(renamed.isSuccess());
        assertEquals("Renamed", renamed.value().getTitle().value());
        assertEquals(LocalDate.of(2027, 1, 10), renamed.value().getDueDate().orElseThrow().value());

        Result<Task> newPastDue = todo.editTask(taskId, "", "", "2027-01-11");
        assertEquals(ErrorCode.INVALID_DUE_DATE, newPastDue.error());
        assertEquals("Renamed", todo.getTasks(listId).value().get(0).getTitle().value());
        assertEquals(LocalDate.of(2027, 1, 10),
                todo.getTasks(listId).value().get(0).getDueDate().orElseThrow().value());
    }

    @Test
    void changeStatusTogglesBothWaysAndPendingCountsStayCorrect() {
        long listId = createList("Work");
        long first = todo.addTask(listId, "first", "کم", "").value().getId().value();
        todo.addTask(listId, "second", "کم", "");

        assertTrue(todo.changeStatus(first, TaskStatus.DONE).isSuccess());
        assertEquals(TaskStatus.DONE, todo.getTasks(listId).value().get(0).getStatus());
        assertEquals(1, todo.getLists().value().get(0).pendingCount());

        assertTrue(todo.changeStatus(first, TaskStatus.PENDING).isSuccess());
        assertEquals(TaskStatus.PENDING, todo.getTasks(listId).value().get(0).getStatus());
        assertEquals(2, todo.getLists().value().get(0).pendingCount());
    }

    @Test
    void changeStatusRejectsSameStatusMissingTaskForeignTaskAndNullTarget() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "task", "کم", "").value().getId().value();

        assertEquals(ErrorCode.SAME_STATUS, todo.changeStatus(taskId, TaskStatus.PENDING).error());
        assertEquals(ErrorCode.NOT_FOUND, todo.changeStatus(999, TaskStatus.DONE).error());
        assertEquals(ErrorCode.INVALID_STATUS, todo.changeStatus(taskId, null).error());
        todo.changeStatus(taskId, TaskStatus.DONE);
        assertEquals(ErrorCode.SAME_STATUS, todo.changeStatus(taskId, TaskStatus.DONE).error());
        assertEquals(0, todo.getLists().value().get(0).pendingCount());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, todo.changeStatus(taskId, TaskStatus.PENDING).error());

        auth.logout();
        auth.login("alice", "secret123");
        assertEquals(TaskStatus.DONE, todo.getTasks(listId).value().get(0).getStatus());
    }

    @Test
    void deleteTaskNeedsConfirmationAndWorksInBothStatuses() {
        long listId = createList("Work");
        long pendingId = todo.addTask(listId, "pending", "کم", "").value().getId().value();

        Result<Boolean> cancelled = todo.deleteTask(pendingId, false);
        assertTrue(cancelled.isSuccess());
        assertFalse(cancelled.value());
        assertEquals(1, todo.getTasks(listId).value().size());

        Result<Boolean> deletedPending = todo.deleteTask(pendingId, true);
        assertTrue(deletedPending.isSuccess());
        assertTrue(deletedPending.value());
        assertTrue(todo.getTasks(listId).value().isEmpty());

        long doneId = todo.addTask(listId, "done", "کم", "").value().getId().value();
        todo.changeStatus(doneId, TaskStatus.DONE);
        assertFalse(todo.deleteTask(doneId, false).value());
        assertEquals(1, todo.getTasks(listId).value().size());
        assertTrue(todo.deleteTask(doneId, true).value());
        assertTrue(todo.getTasks(listId).value().isEmpty());
    }

    @Test
    void deleteTaskRejectsMissingAndForeignIdsAndKeepsForeignTask() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "task", "کم", "").value().getId().value();
        assertEquals(ErrorCode.NOT_FOUND, todo.deleteTask(999, true).error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, todo.deleteTask(taskId, true).error());
        assertEquals(ErrorCode.NOT_FOUND, todo.deleteTask(taskId, false).error());

        auth.logout();
        auth.login("alice", "secret123");
        assertEquals(1, todo.getTasks(listId).value().size());
    }

    @Test
    void overdueReportIncludesOwnPendingPastTasksSortedByDueThenIdWithListNames() {
        clock.setDate(LocalDate.of(2027, 1, 1));
        long alpha = createList("Alpha");
        long beta = createList("Beta");

        long oldId = todo.addTask(alpha, "old", "زیاد", "2027-01-05").value().getId().value();
        long midBetaId = todo.addTask(beta, "mid-beta", "کم", "2027-01-08").value().getId().value();
        long midAlphaId = todo.addTask(alpha, "mid-alpha", "متوسط", "2027-01-08").value().getId().value();
        todo.addTask(alpha, "due-today", "کم", "2027-01-10");
        todo.addTask(beta, "future", "کم", "2027-01-12");
        todo.addTask(alpha, "no-due", "کم", "");
        long doneId = todo.addTask(beta, "done-old", "کم", "2027-01-02").value().getId().value();
        todo.changeStatus(doneId, TaskStatus.DONE);

        clock.setDate(TODAY);

        Result<List<OverdueTask>> result = todo.getOverdueTasks();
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
        todo.addTask(listId, "future", "کم", "2027-01-11");

        Result<List<OverdueTask>> none = todo.getOverdueTasks();
        assertTrue(none.isSuccess());
        assertTrue(none.value().isEmpty());

        clock.setDate(LocalDate.of(2027, 1, 1));
        long overdueId = todo.addTask(listId, "old", "کم", "2027-01-02").value().getId().value();
        clock.setDate(TODAY);
        assertEquals(1, todo.getOverdueTasks().value().size());
        assertEquals(overdueId, todo.getOverdueTasks().value().get(0).taskId().value());

        auth.logout();
        registerAndLogin("bob");
        assertTrue(todo.getOverdueTasks().value().isEmpty());
    }

    @Test
    void taskDueTodayIsNotOverdueUntilTheClockMovesPastIt() {
        long listId = createList("Work");
        long taskId = todo.addTask(listId, "today", "کم", "2027-01-10").value().getId().value();

        assertTrue(todo.getOverdueTasks().value().isEmpty());

        clock.setDate(LocalDate.of(2027, 1, 11));
        List<OverdueTask> overdue = todo.getOverdueTasks().value();
        assertEquals(1, overdue.size());
        assertEquals(taskId, overdue.get(0).taskId().value());
    }

    private long createList(String name) {
        Result<TodoList> result = todo.createList(name);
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
