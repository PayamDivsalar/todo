package com.payamdivsalar.todo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.infrastructure.InMemoryTodoListRepository;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.ListSummary;
import com.payamdivsalar.todo.model.OverdueTask;
import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.testsupport.FailingTodoListRepository;
import com.payamdivsalar.todo.testsupport.FailingTodoListRepository.Operation;
import com.payamdivsalar.todo.testsupport.FailingUserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Proves that repository failures are reported as DATA_ACCESS_ERROR and are
 * never confused with not-found, empty results, invalid credentials or other
 * business outcomes.
 */
class DataAccessFailureTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-10T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void authReportsDataAccessErrorInsteadOfInvalidCredentialsOrTakenUsername() {
        Session session = new Session();
        FailingUserRepository users = new FailingUserRepository(new InMemoryUserRepository());
        AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(1_000), session);
        assertTrue(auth.register("alice", "secret123").isSuccess());

        users.failOn(FailingUserRepository.Operation.FIND_BY_USERNAME);
        Result<User> login = auth.login("alice", "secret123");
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, login.error());
        assertFalse(session.isLoggedIn());
        assertNotEquals(ErrorCode.INVALID_CREDENTIALS, login.error());

        Result<User> register = auth.register("bob", "secret123");
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, register.error());
        assertNotEquals(ErrorCode.USERNAME_TAKEN, register.error());
        users.clearFailures();
        assertTrue(auth.login("alice", "secret123").isSuccess());
    }

    @Test
    void authSaveFailureReturnsDataAccessErrorAndDoesNotConsumeUserId() {
        Session session = new Session();
        FailingUserRepository users = new FailingUserRepository(new InMemoryUserRepository());
        AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(1_000), session);

        users.failOn(FailingUserRepository.Operation.SAVE);
        Result<User> failed = auth.register("alice", "secret123");
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, failed.error());
        assertFalse(session.isLoggedIn());

        users.clearFailures();
        Result<User> registered = auth.register("alice", "secret123");
        assertTrue(registered.isSuccess());
        assertEquals(1, registered.value().getId().value());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, auth.login("alice", "wrong-pass").error());
        assertTrue(auth.login("alice", "secret123").isSuccess());
    }

    @Test
    void listSearchFailureIsNotEmptyAndDoesNotLookLikeNotFound() {
        Session session = new Session();
        registerAndLogin(session, "alice");
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        ListService service = new ListService(lists, session);

        lists.failOn(Operation.FIND_ALL_BY_OWNER);
        Result<List<ListSummary>> view = service.getLists();
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, view.error());
        assertNotEquals(ErrorCode.NOT_FOUND, view.error());
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, service.createList("Work").error());

        lists.clearFailures();
        Result<List<ListSummary>> empty = service.getLists();
        assertTrue(empty.isSuccess());
        assertTrue(empty.value().isEmpty());
    }

    @Test
    void listSaveFailureDoesNotPersistOrConsumeListId() {
        Session session = new Session();
        registerAndLogin(session, "alice");
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        ListService service = new ListService(lists, session);

        lists.failOn(Operation.SAVE);
        Result<TodoList> failed = service.createList("Work");
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, failed.error());
        lists.clearFailures();
        assertTrue(service.getLists().value().isEmpty());

        Result<TodoList> created = service.createList("Work");
        assertTrue(created.isSuccess());
        assertEquals(1, created.value().getId().value());
    }

    @Test
    void listDeleteFailuresReturnDataAccessErrorAndLeaveDataUnchanged() {
        Session session = new Session();
        registerAndLogin(session, "alice");
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        ListService service = new ListService(lists, session);
        long listId = service.createList("Work").value().getId().value();

        lists.failOn(Operation.FIND_BY_ID);
        Result<Void> findFailed = service.deleteList(listId);
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, findFailed.error());
        assertNotEquals(ErrorCode.NOT_FOUND, findFailed.error());

        lists.clearFailures();
        lists.failOn(Operation.DELETE_BY_ID);
        Result<Void> deleteFailed = service.deleteList(listId);
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, deleteFailed.error());
        lists.clearFailures();
        assertEquals(1, service.getLists().value().size());
        assertTrue(service.getLists().value().get(0).listId().equals(ListId.of(listId)));
    }

    @Test
    void taskSearchFailureIsNotEmptyAndDoesNotLookLikeNotFound() {
        Session session = new Session();
        registerAndLogin(session, "alice");
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        ListService listService = new ListService(lists, session);
        TaskService taskService = new TaskService(lists, session, CLOCK);
        long listId = listService.createList("Work").value().getId().value();
        long taskId = taskService.addTask(listId, "Task", Priority.LOW.label(), "").value().getId().value();

        lists.failOn(Operation.FIND_BY_ID);
        Result<List<Task>> view = taskService.getTasks(listId);
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, view.error());
        assertNotEquals(ErrorCode.NOT_FOUND, view.error());
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, taskService.addTask(listId, "Other", Priority.LOW.label(), "").error());

        lists.clearFailures();
        lists.failOn(Operation.FIND_ALL_BY_OWNER);
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, taskService.editTask(taskId, "X", "", "").error());
        assertNotEquals(ErrorCode.NOT_FOUND, taskService.editTask(taskId, "X", "", "").error());
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, taskService.changeStatus(taskId, TaskStatus.DONE).error());
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, taskService.deleteTask(taskId, true).error());
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, taskService.deleteTask(taskId, false).error());
    }

    @Test
    void taskSaveFailureReturnsDataAccessErrorLeavesDataUnchangedAndConsumesNoId() {
        Session session = new Session();
        registerAndLogin(session, "alice");
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        ListService listService = new ListService(lists, session);
        TaskService taskService = new TaskService(lists, session, CLOCK);
        long listId = listService.createList("Work").value().getId().value();

        lists.failOn(Operation.SAVE);
        Result<Task> addFailed = taskService.addTask(listId, "First", Priority.MEDIUM.label(), "");
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, addFailed.error());
        lists.clearFailures();
        assertTrue(taskService.getTasks(listId).value().isEmpty());

        Result<Task> added = taskService.addTask(listId, "First", Priority.MEDIUM.label(), "");
        assertTrue(added.isSuccess());
        assertEquals(1, added.value().getId().value());
        long taskId = added.value().getId().value();

        lists.failOn(Operation.SAVE);
        Result<Task> editFailed = taskService.editTask(taskId, "Changed", Priority.HIGH.label(), "");
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, editFailed.error());
        Result<Task> statusFailed = taskService.changeStatus(taskId, TaskStatus.DONE);
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, statusFailed.error());
        Result<Boolean> deleteFailed = taskService.deleteTask(taskId, true);
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, deleteFailed.error());

        lists.clearFailures();
        List<Task> stored = taskService.getTasks(listId).value();
        assertEquals(1, stored.size());
        Task task = stored.get(0);
        assertEquals("First", task.getTitle().value());
        assertEquals(Priority.MEDIUM, task.getPriority());
        assertEquals(TaskStatus.PENDING, task.getStatus());
    }

    @Test
    void overdueFailureIsNotEmptyAndDoesNotLookLikeNoOverdueTasks() {
        Session session = new Session();
        registerAndLogin(session, "alice");
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        OverdueService service = new OverdueService(lists, session, CLOCK);

        lists.failOn(Operation.FIND_ALL_BY_OWNER);
        Result<List<OverdueTask>> failed = service.getOverdueTasks();
        assertEquals(ErrorCode.DATA_ACCESS_ERROR, failed.error());
        assertNotEquals(ErrorCode.NOT_FOUND, failed.error());

        lists.clearFailures();
        Result<List<OverdueTask>> empty = service.getOverdueTasks();
        assertTrue(empty.isSuccess());
        assertTrue(empty.value().isEmpty());
    }

    private static void registerAndLogin(Session session, String username) {
        AuthService auth = new AuthService(
                new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1_000), session);
        assertTrue(auth.register(username, "secret123").isSuccess());
        assertTrue(auth.login(username, "secret123").isSuccess());
    }
}
