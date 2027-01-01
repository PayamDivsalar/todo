package com.payamdivsalar.todo.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EntitiesTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);
    private static final TaskTitle TITLE = TaskTitle.of("buy milk");
    private static final TaskTitle OTHER_TITLE = TaskTitle.of("buy bread");

    @Test
    void newTaskStartsPendingAndKeepsOptionalDueDate() {
        Task task = new Task(TaskId.of(1), TITLE, Priority.MEDIUM, Optional.empty());

        assertEquals(TaskId.of(1), task.getId());
        assertEquals(TITLE, task.getTitle());
        assertEquals(Priority.MEDIUM, task.getPriority());
        assertEquals(Optional.empty(), task.getDueDate());
        assertEquals(TaskStatus.PENDING, task.getStatus());
    }

    @Test
    void pendingTaskCanBeEditedAndDueDateRemoved() {
        DueDate due = DueDate.of(TODAY);
        Task task = new Task(TaskId.of(1), TITLE, Priority.LOW, Optional.of(due));

        task.edit(OTHER_TITLE, Priority.HIGH, Optional.empty());

        assertEquals(OTHER_TITLE, task.getTitle());
        assertEquals(Priority.HIGH, task.getPriority());
        assertEquals(Optional.empty(), task.getDueDate());
    }

    @Test
    void doneTaskCannotBeEditedAndNothingChanges() {
        DueDate due = DueDate.of(TODAY);
        Task task = new Task(TaskId.of(1), TITLE, Priority.LOW, Optional.of(due));
        task.changeStatus(TaskStatus.DONE);

        assertThrows(IllegalStateException.class,
                () -> task.edit(OTHER_TITLE, Priority.HIGH, Optional.empty()));
        assertEquals(TITLE, task.getTitle());
        assertEquals(Priority.LOW, task.getPriority());
        assertEquals(Optional.of(due), task.getDueDate());
        assertEquals(TaskStatus.DONE, task.getStatus());
    }

    @Test
    void statusCanToggleButSameStatusIsRejected() {
        Task task = new Task(TaskId.of(1), TITLE, Priority.LOW, Optional.empty());

        task.changeStatus(TaskStatus.DONE);
        assertEquals(TaskStatus.DONE, task.getStatus());
        assertThrows(IllegalStateException.class, () -> task.changeStatus(TaskStatus.DONE));

        task.changeStatus(TaskStatus.PENDING);
        assertEquals(TaskStatus.PENDING, task.getStatus());
        assertThrows(IllegalStateException.class, () -> task.changeStatus(TaskStatus.PENDING));
        assertThrows(IllegalArgumentException.class, () -> task.changeStatus(null));
    }

    @Test
    void overdueMeansPendingWithDueDateBeforeToday() {
        Task past = new Task(TaskId.of(1), TITLE, Priority.LOW,
                Optional.of(DueDate.of(TODAY.minusDays(1))));
        Task today = new Task(TaskId.of(2), TITLE, Priority.LOW, Optional.of(DueDate.of(TODAY)));
        Task future = new Task(TaskId.of(3), TITLE, Priority.LOW,
                Optional.of(DueDate.of(TODAY.plusDays(1))));
        Task noDue = new Task(TaskId.of(4), TITLE, Priority.LOW, Optional.empty());
        Task donePast = new Task(TaskId.of(5), TITLE, Priority.LOW,
                Optional.of(DueDate.of(TODAY.minusDays(5))));
        donePast.changeStatus(TaskStatus.DONE);

        assertTrue(past.isOverdue(TODAY));
        assertFalse(today.isOverdue(TODAY));
        assertFalse(future.isOverdue(TODAY));
        assertFalse(noDue.isOverdue(TODAY));
        assertFalse(donePast.isOverdue(TODAY));
    }

    @Test
    void todoListTracksOwnershipTasksCountsAndOverdueFilter() {
        TodoList list = new TodoList(ListId.of(1), UserId.of(10), ListName.of("work"));
        assertTrue(list.isOwnedBy(UserId.of(10)));
        assertFalse(list.isOwnedBy(UserId.of(11)));
        assertTrue(list.isEmpty());
        assertEquals(0, list.countPendingTasks());

        Task pastPending = list.addTask(TaskId.of(1), TITLE, Priority.LOW,
                Optional.of(DueDate.of(TODAY.minusDays(2))));
        Task todayPending = list.addTask(TaskId.of(2), OTHER_TITLE, Priority.HIGH,
                Optional.of(DueDate.of(TODAY)));
        Task pastDone = list.addTask(TaskId.of(3), TITLE, Priority.MEDIUM,
                Optional.of(DueDate.of(TODAY.minusDays(1))));

        assertFalse(list.isEmpty());
        assertEquals(3, list.countPendingTasks());
        assertEquals(Optional.of(pastPending), list.findTask(TaskId.of(1)));
        assertEquals(Optional.empty(), list.findTask(TaskId.of(99)));
        assertEquals(3, list.getTasks().size());

        pastDone.changeStatus(TaskStatus.DONE);
        assertEquals(2, list.countPendingTasks());
        List<Task> overdue = list.findOverdueTasks(TODAY);
        assertEquals(List.of(pastPending), overdue);

        list.removeTask(TaskId.of(1));
        assertEquals(Optional.empty(), list.findTask(TaskId.of(1)));
        assertEquals(2, list.getTasks().size());
        assertEquals(1, list.countPendingTasks());

        list.removeTask(TaskId.of(2));
        list.removeTask(TaskId.of(3));
        assertTrue(list.isEmpty());
        assertEquals(0, list.countPendingTasks());
    }

    @Test
    void todoListRejectsDuplicateTaskIds() {
        TodoList list = new TodoList(ListId.of(1), UserId.of(10), ListName.of("work"));
        list.addTask(TaskId.of(1), TITLE, Priority.LOW, Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> list.addTask(TaskId.of(1), OTHER_TITLE, Priority.HIGH, Optional.empty()));
        assertEquals(1, list.getTasks().size());
    }

    @Test
    void userAuthenticatesOnlyWithCorrectPassword() {
        PasswordHasher hasher = new Pbkdf2PasswordHasher(1_000);
        User user = new User(UserId.of(1), Username.of("payam"), hasher.hash("secret123"));

        assertEquals(UserId.of(1), user.getId());
        assertEquals(Username.of("payam"), user.getUsername());
        assertTrue(user.authenticate("secret123", hasher));
        assertFalse(user.authenticate("wrong-pass", hasher));
    }

    @Test
    void unchangedPastDueDateRemainsValidWhenEditingOtherFields() {
        DueDate past = DueDate.of(LocalDate.of(2020, 1, 1));
        Task task = new Task(TaskId.of(1), TITLE, Priority.LOW, Optional.of(past));

        task.edit(OTHER_TITLE, Priority.HIGH, Optional.of(past));

        assertEquals(Optional.of(past), task.getDueDate());
        assertEquals(OTHER_TITLE, task.getTitle());
    }
}
