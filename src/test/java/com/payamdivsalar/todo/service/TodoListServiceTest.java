package com.payamdivsalar.todo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.InMemoryTodoListRepository;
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
    void createListTrimsNameAndStartsEmpty() {
        Result<TodoList> result = listService.createList("  Work  ");

        assertTrue(result.isSuccess());
        assertEquals("Work", result.value().getName().value());
        assertEquals(1, result.value().getId().value());

        List<ListSummary> summaries = listService.getLists().value();
        assertEquals(1, summaries.size());
        assertEquals("Work", summaries.get(0).name().value());
        assertEquals(0, summaries.get(0).pendingCount());
    }

    @Test
    void createListRejectsInvalidNamesWithoutChangingData() {
        assertEquals(ErrorCode.INVALID_LIST_NAME, listService.createList(null).error());
        assertEquals(ErrorCode.INVALID_LIST_NAME, listService.createList("").error());
        assertEquals(ErrorCode.INVALID_LIST_NAME, listService.createList("   ").error());
        assertEquals(ErrorCode.INVALID_LIST_NAME, listService.createList("x".repeat(41)).error());
        assertTrue(listService.getLists().value().isEmpty());

        Result<TodoList> valid = listService.createList("x".repeat(40));
        assertTrue(valid.isSuccess());
        assertEquals(1, valid.value().getId().value());
    }

    @Test
    void createListRejectsDuplicateNamePerUserButAllowsItForAnotherUser() {
        assertTrue(listService.createList("Work").isSuccess());

        assertEquals(ErrorCode.LIST_NAME_TAKEN, listService.createList("  Work  ").error());
        assertEquals(1, listService.getLists().value().size());

        assertTrue(listService.createList("work").isSuccess());

        auth.logout();
        registerAndLogin("bob");
        assertTrue(listService.createList("Work").isSuccess());
    }

    @Test
    void viewListsShowsPendingCountsIncludingZeroForEmptyLists() {
        Result<TodoList> first = listService.createList("First");
        Result<TodoList> second = listService.createList("Second");
        Result<Task> task1 = taskService.addTask(first.value().getId().value(), "t1", "کم", "");
        taskService.addTask(first.value().getId().value(), "t2", "متوسط", "");
        taskService.addTask(first.value().getId().value(), "t3", "زیاد", "");
        taskService.changeStatus(task1.value().getId().value(), TaskStatus.DONE);

        List<ListSummary> summaries = listService.getLists().value();

        assertEquals(2, summaries.size());
        assertEquals("First", summaries.get(0).name().value());
        assertEquals(2, summaries.get(0).pendingCount());
        assertEquals(second.value().getId(), summaries.get(1).listId());
        assertEquals(0, summaries.get(1).pendingCount());
    }

    @Test
    void viewListsReturnsEmptyResultWhenUserHasNoLists() {
        Result<List<ListSummary>> result = listService.getLists();

        assertTrue(result.isSuccess());
        assertTrue(result.value().isEmpty());
    }

    @Test
    void viewListsDoesNotShowOtherUsersLists() {
        listService.createList("Alice list");
        auth.logout();
        registerAndLogin("bob");

        assertTrue(listService.getLists().value().isEmpty());
        listService.createList("Bob list");
        assertEquals(1, listService.getLists().value().size());
        assertEquals("Bob list", listService.getLists().value().get(0).name().value());
    }

    @Test
    void deleteEmptyListAndAllowNameReuse() {
        Result<TodoList> created = listService.createList("Temp");

        Result<Void> deleted = listService.deleteList(created.value().getId().value());

        assertTrue(deleted.isSuccess());
        assertTrue(listService.getLists().value().isEmpty());
        assertTrue(listService.createList("Temp").isSuccess());
    }

    @Test
    void deleteListRejectsListWithPendingOrDoneTaskAndKeepsIt() {
        Result<TodoList> list = listService.createList("Busy");
        long listId = list.value().getId().value();
        Result<Task> task = taskService.addTask(listId, "pending task", "کم", "");

        assertEquals(ErrorCode.LIST_NOT_EMPTY, listService.deleteList(listId).error());
        assertEquals(1, taskService.getTasks(listId).value().size());

        taskService.changeStatus(task.value().getId().value(), TaskStatus.DONE);
        assertEquals(ErrorCode.LIST_NOT_EMPTY, listService.deleteList(listId).error());
        assertEquals(1, taskService.getTasks(listId).value().size());
        assertEquals(1, listService.getLists().value().size());

        assertTrue(taskService.deleteTask(task.value().getId().value(), true).value());
        assertTrue(listService.deleteList(listId).isSuccess());
    }

    @Test
    void deleteListRejectsMissingAndForeignIdsWithoutChanges() {
        Result<TodoList> aliceList = listService.createList("Alice list");
        long foreignId = aliceList.value().getId().value();

        assertEquals(ErrorCode.NOT_FOUND, listService.deleteList(999).error());

        auth.logout();
        registerAndLogin("bob");
        assertEquals(ErrorCode.NOT_FOUND, listService.deleteList(foreignId).error());

        auth.logout();
        auth.login("alice", "secret123");
        assertEquals(1, listService.getLists().value().size());
    }

    @Test
    void protectedOperationsRequireLoginAgainAfterLogout() {
        Result<TodoList> list = listService.createList("Work");
        long listId = list.value().getId().value();
        Result<Task> task = taskService.addTask(listId, "task", "کم", "");
        long taskId = task.value().getId().value();

        auth.logout();

        assertEquals(ErrorCode.NOT_LOGGED_IN, listService.createList("New").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, listService.getLists().error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, listService.deleteList(listId).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, taskService.addTask(listId, "x", "کم", "").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, taskService.getTasks(listId).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, taskService.editTask(taskId, "x", "کم", "").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, taskService.changeStatus(taskId, TaskStatus.DONE).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, taskService.deleteTask(taskId, true).error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, overdueService.getOverdueTasks().error());

        assertTrue(auth.login("alice", "secret123").isSuccess());
        assertEquals(1, listService.getLists().value().size());
        assertEquals(TaskStatus.PENDING, taskService.getTasks(listId).value().get(0).getStatus());
    }

    @Test
    void operationsBeforeAnyLoginAreRejected() {
        Session freshSession = new Session();
        InMemoryTodoListRepository freshRepository = new InMemoryTodoListRepository();
        ListService freshListService = new ListService(freshRepository, freshSession);
        OverdueService freshOverdueService = new OverdueService(freshRepository, freshSession, new MutableClock(TODAY));

        assertEquals(ErrorCode.NOT_LOGGED_IN, freshListService.getLists().error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, freshListService.createList("x").error());
        assertEquals(ErrorCode.NOT_LOGGED_IN, freshOverdueService.getOverdueTasks().error());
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
