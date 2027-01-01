package com.payamdivsalar.todo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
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

class TodoListServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);

    private Session session;
    private AuthService auth;
    private TodoService todo;

    @BeforeEach
    void setUp() {
        session = new Session();
        auth = new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1_000), session);
        todo = new TodoService(session, new MutableClock(TODAY));
        registerAndLogin("alice");
    }

    @Test
    void createListTrimsNameAndStartsEmpty() {
        Result<TodoList> result = todo.createList("  Work  ");

        assertTrue(result.isSuccess());
        assertEquals("Work", result.value().getName().value());
        assertEquals(1, result.value().getId().value());

        List<ListSummary> summaries = todo.getLists().value();
        assertEquals(1, summaries.size());
        assertEquals("Work", summaries.get(0).name().value());
        assertEquals(0, summaries.get(0).pendingCount());
    }

    @Test
    void createListRejectsInvalidNamesWithoutChangingData() {
        assertEquals(ErrorCode.INVALID_LIST_NAME, todo.createList(null).error());
        assertEquals(ErrorCode.INVALID_LIST_NAME, todo.createList("").error());
        assertEquals(ErrorCode.INVALID_LIST_NAME, todo.createList("   ").error());
        assertEquals(ErrorCode.INVALID_LIST_NAME, todo.createList("x".repeat(41)).error());
        assertTrue(todo.getLists().value().isEmpty());

        Result<TodoList> valid = todo.createList("x".repeat(40));
        assertTrue(valid.isSuccess());
        assertEquals(1, valid.value().getId().value());
    }

    @Test
    void createListRejectsDuplicateNamePerUserButAllowsItForAnotherUser() {
        assertTrue(todo.createList("Work").isSuccess());

        assertEquals(ErrorCode.LIST_NAME_TAKEN, todo.createList("  Work  ").error());
        assertEquals(1, todo.getLists().value().size());

        assertTrue(todo.createList("work").isSuccess());

        auth.logout();
        registerAndLogin("bob");
        assertTrue(todo.createList("Work").isSuccess());
    }

    @Test
    void viewListsShowsPendingCountsIncludingZeroForEmptyLists() {
        Result<TodoList> first = todo.createList("First");
        Result<TodoList> second = todo.createList("Second");
        Result<Task> task1 = todo.addTask(first.value().getId().value(), "t1", "کم", "");
        todo.addTask(first.value().getId().value(), "t2", "متوسط", "");
        todo.addTask(first.value().getId().value(), "t3", "زیاد", "");
        todo.changeStatus(task1.value().getId().value(), TaskStatus.DONE);

        List<ListSummary> summaries = todo.getLists().value();

        assertEquals(2, summaries.size());
        assertEquals("First", summaries.get(0).name().value());
        assertEquals(2, summaries.get(0).pendingCount());
        assertEquals(second.value().getId(), summaries.get(1).listId());
        assertEquals(0, summaries.get(1).pendingCount());
    }

    @Test
    void viewListsReturnsEmptyResultWhenUserHasNoLists() {
        Result<List<ListSummary>> result = todo.getLists();

        assertTrue(result.isSuccess());
        assertTrue(result.value().isEmpty());
    }

    @Test
    void viewListsDoesNotShowOtherUsersLists() {
        todo.createList("Alice list");
        auth.logout();
        registerAndLogin("bob");

        assertTrue(todo.getLists().value().isEmpty());
        todo.createList("Bob list");
        assertEquals(1, todo.getLists().value().size());
        assertEquals("Bob list", todo.getLists().value().get(0).name().value());
    }

    @Test
    void deleteEmptyListAndAllowNameReuse() {
        Result<TodoList> created = todo.createList("Temp");

        Result<Void> deleted = todo.deleteList(created.value().getId().value());

        assertTrue(deleted.isSuccess());
        assertTrue(todo.getLists().value().isEmpty());
        assertTrue(todo.createList("Temp").isSuccess());
    }

    @Test
    void deleteListRejectsListWithPendingOrDoneTaskAndKeepsIt() {
        Result<TodoList> list = todo.createList("Busy");
        long listId = list.value().getId().value();
        Result<Task> task = todo.addTask(listId, "pending task", "کم", "");

        assertEquals(ErrorCode.LIST_NOT_EMPTY, todo.deleteList(listId).error());
        assertEquals(1, todo.getTasks(listId).value().size());

        todo.changeStatus(task.value().getId().value(), TaskStatus.DONE);
        assertEquals(ErrorCode.LIST_NOT_EMPTY, todo.deleteList(listId).error());
        assertEquals(1, todo.getTasks(listId).value().size());
        assertEquals(1, todo.getLists().value().size());

        assertTrue(todo.deleteTask(task.value().getId().value(), true).value());
        assertTrue(todo.deleteList(listId).isSuccess());
    }

    @Test
    void deleteListRejectsMissingAndForeignIdsWithoutChanges() {
        Result<TodoList> aliceList = todo.createList("Alice list");
        long foreignId = aliceList.value().getId().value();

        assertEquals(ErrorCode.NOT_FOUND, todo.deleteList(999).error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, todo.deleteList(foreignId).error());

        auth.logout();
        auth.login("alice", "secret123");
        assertEquals(1, todo.getLists().value().size());
    }

    @Test
    void protectedOperationsRequireLoginAgainAfterLogout() {
        Result<TodoList> list = todo.createList("Work");
        long listId = list.value().getId().value();
        Result<Task> task = todo.addTask(listId, "task", "کم", "");
        long taskId = task.value().getId().value();

        auth.logout();

        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.createList("New").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.getLists().error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.deleteList(listId).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.addTask(listId, "x", "کم", "").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.getTasks(listId).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.editTask(taskId, "x", "کم", "").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.changeStatus(taskId, TaskStatus.DONE).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.deleteTask(taskId, true).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, todo.getOverdueTasks().error());

        assertTrue(auth.login("alice", "secret123").isSuccess());
        assertEquals(1, todo.getLists().value().size());
        assertEquals(TaskStatus.PENDING, todo.getTasks(listId).value().get(0).getStatus());
    }

    @Test
    void operationsBeforeAnyLoginAreRejected() {
        Session freshSession = new Session();
        TodoService freshTodo = new TodoService(freshSession, new MutableClock(TODAY));

        assertEquals(ErrorCode.NOT_LOGGED_IN, freshTodo.getLists().error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, freshTodo.createList("x").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, freshTodo.getOverdueTasks().error());
        assertFalse(freshSession.isLoggedIn());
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
