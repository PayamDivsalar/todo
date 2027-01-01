package com.payamdivsalar.todo.service.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.model.DueDate;
import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.ListName;
import com.payamdivsalar.todo.model.PasswordHash;
import com.payamdivsalar.todo.model.Priority;
import com.payamdivsalar.todo.model.Task;
import com.payamdivsalar.todo.model.TaskId;
import com.payamdivsalar.todo.model.TaskStatus;
import com.payamdivsalar.todo.model.TaskTitle;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.model.Username;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Shared contract test suite for repository implementations. Any implementation
 * of {@link UserRepository} or {@link TodoListRepository} must pass this suite
 * through its own concrete subclass.
 */
public abstract class RepositoryContract {
    private static final LocalDate DUE = LocalDate.of(2030, 1, 1);

    protected abstract UserRepository createUserRepository();

    protected abstract TodoListRepository createTodoListRepository();

    @Test
    void userRepositoryReturnsEmptyWhenUsernameIsAbsent() {
        UserRepository repository = createUserRepository();

        Optional<User> found = repository.findByUsername(Username.of("nobody"));

        assertNotNull(found);
        assertTrue(found.isEmpty());
    }

    @Test
    void userRepositorySavesAndFindsByExactCaseSensitiveUsername() {
        UserRepository repository = createUserRepository();
        User alice = user(1, "alice");
        repository.save(alice);

        assertEquals(Optional.of(alice), repository.findByUsername(Username.of("alice")));
        assertTrue(repository.findByUsername(Username.of("Alice")).isEmpty());
        assertTrue(repository.findByUsername(Username.of("bob")).isEmpty());
    }

    @Test
    void userRepositoryReplacesUserWithSameId() {
        UserRepository repository = createUserRepository();
        repository.save(user(1, "alice"));
        User replacement = user(1, "alice-renamed");
        repository.save(replacement);

        assertTrue(repository.findByUsername(Username.of("alice")).isEmpty());
        assertEquals(Optional.of(replacement), repository.findByUsername(Username.of("alice-renamed")));
    }

    @Test
    void userRepositoryRejectsNullArguments() {
        UserRepository repository = createUserRepository();

        assertThrows(NullPointerException.class, () -> repository.findByUsername(null));
        assertThrows(NullPointerException.class, () -> repository.save(null));
    }

    @Test
    void todoListRepositoryReturnsEmptyResultsForMissingData() {
        TodoListRepository repository = createTodoListRepository();

        Optional<TodoList> missing = repository.findById(ListId.of(99));
        List<TodoList> owned = repository.findAllByOwner(UserId.of(99));

        assertNotNull(missing);
        assertTrue(missing.isEmpty());
        assertNotNull(owned);
        assertTrue(owned.isEmpty());
    }

    @Test
    void todoListRepositorySavesAndLoadsDeepCopyWithAllTaskFields() {
        TodoListRepository repository = createTodoListRepository();
        TodoList original = list(1, 10, "Work");
        original.addTask(TaskId.of(1), TaskTitle.of("First"), Priority.HIGH,
                Optional.of(DueDate.of(DUE)));
        Task done = original.addTask(TaskId.of(2), TaskTitle.of("Second"), Priority.LOW, Optional.empty());
        done.changeStatus(TaskStatus.DONE);
        repository.save(original);

        TodoList loaded = repository.findById(ListId.of(1)).orElseThrow();

        assertEquals(ListId.of(1), loaded.getId());
        assertEquals(ListName.of("Work"), loaded.getName());
        assertTrue(loaded.isOwnedBy(UserId.of(10)));
        assertFalse(loaded.isOwnedBy(UserId.of(11)));
        assertEquals(2, loaded.getTasks().size());
        Task first = loaded.getTasks().get(0);
        assertEquals(TaskId.of(1), first.getId());
        assertEquals(TaskTitle.of("First"), first.getTitle());
        assertEquals(Priority.HIGH, first.getPriority());
        assertEquals(Optional.of(DueDate.of(DUE)), first.getDueDate());
        assertEquals(TaskStatus.PENDING, first.getStatus());
        Task second = loaded.getTasks().get(1);
        assertEquals(TaskId.of(2), second.getId());
        assertEquals(Optional.empty(), second.getDueDate());
        assertEquals(TaskStatus.DONE, second.getStatus());

        loaded.addTask(TaskId.of(3), TaskTitle.of("Only in copy"), Priority.LOW, Optional.empty());
        original.addTask(TaskId.of(4), TaskTitle.of("Only in original"), Priority.LOW, Optional.empty());
        assertEquals(2, repository.findById(ListId.of(1)).orElseThrow().getTasks().size());
    }

    @Test
    void todoListRepositoryPersistsChangesOnlyThroughSave() {
        TodoListRepository repository = createTodoListRepository();
        repository.save(list(1, 10, "Work"));

        TodoList copy = repository.findById(ListId.of(1)).orElseThrow();
        copy.addTask(TaskId.of(1), TaskTitle.of("Saved later"), Priority.MEDIUM, Optional.empty());
        assertTrue(repository.findById(ListId.of(1)).orElseThrow().getTasks().isEmpty());

        repository.save(copy);
        assertEquals(1, repository.findById(ListId.of(1)).orElseThrow().getTasks().size());

        TodoList secondCopy = repository.findById(ListId.of(1)).orElseThrow();
        secondCopy.removeTask(TaskId.of(1));
        assertEquals(1, repository.findById(ListId.of(1)).orElseThrow().getTasks().size());

        repository.save(secondCopy);
        assertTrue(repository.findById(ListId.of(1)).orElseThrow().getTasks().isEmpty());
    }

    @Test
    void todoListRepositoryFindAllByOwnerFiltersPreservesOrderAndReturnsCopies() {
        TodoListRepository repository = createTodoListRepository();
        repository.save(list(1, 10, "First"));
        repository.save(list(2, 20, "Other"));
        repository.save(list(3, 10, "Second"));

        List<TodoList> owner10 = repository.findAllByOwner(UserId.of(10));
        List<TodoList> owner20 = repository.findAllByOwner(UserId.of(20));

        assertEquals(2, owner10.size());
        assertEquals(ListName.of("First"), owner10.get(0).getName());
        assertEquals(ListName.of("Second"), owner10.get(1).getName());
        assertEquals(1, owner20.size());
        assertEquals(ListName.of("Other"), owner20.get(0).getName());
        assertTrue(repository.findAllByOwner(UserId.of(30)).isEmpty());

        assertThrows(UnsupportedOperationException.class,
                () -> owner10.add(list(9, 10, "Not allowed")));
        owner10.get(0).addTask(TaskId.of(9), TaskTitle.of("Copy only"), Priority.LOW, Optional.empty());
        assertTrue(repository.findById(ListId.of(1)).orElseThrow().getTasks().isEmpty());
    }

    @Test
    void todoListRepositoryReplacesAggregateWithSameId() {
        TodoListRepository repository = createTodoListRepository();
        TodoList original = list(1, 10, "Work");
        original.addTask(TaskId.of(1), TaskTitle.of("Old"), Priority.LOW, Optional.empty());
        repository.save(original);

        TodoList replacement = repository.findById(ListId.of(1)).orElseThrow();
        replacement.removeTask(TaskId.of(1));
        replacement.addTask(TaskId.of(2), TaskTitle.of("New"), Priority.HIGH, Optional.empty());
        repository.save(replacement);

        TodoList loaded = repository.findById(ListId.of(1)).orElseThrow();
        assertEquals(1, loaded.getTasks().size());
        assertEquals(TaskTitle.of("New"), loaded.getTasks().get(0).getTitle());
        assertEquals(1, repository.findAllByOwner(UserId.of(10)).size());
    }

    @Test
    void todoListRepositoryDeleteByIdRemovesExistingAndIgnoresMissingIds() {
        TodoListRepository repository = createTodoListRepository();
        repository.save(list(1, 10, "Keep"));
        repository.save(list(2, 10, "Delete"));
        repository.save(list(3, 20, "Other user"));

        repository.deleteById(ListId.of(2));
        repository.deleteById(ListId.of(999));

        assertTrue(repository.findById(ListId.of(2)).isEmpty());
        assertEquals(1, repository.findAllByOwner(UserId.of(10)).size());
        assertEquals(ListName.of("Keep"), repository.findAllByOwner(UserId.of(10)).get(0).getName());
        assertTrue(repository.findById(ListId.of(3)).isPresent());
    }

    @Test
    void todoListRepositoryRejectsNullArguments() {
        TodoListRepository repository = createTodoListRepository();

        assertThrows(NullPointerException.class, () -> repository.findById(null));
        assertThrows(NullPointerException.class, () -> repository.findAllByOwner(null));
        assertThrows(NullPointerException.class, () -> repository.save(null));
        assertThrows(NullPointerException.class, () -> repository.deleteById(null));
    }

    private static User user(long id, String username) {
        return new User(UserId.of(id), Username.of(username), PasswordHash.of("hash-" + id));
    }

    private static TodoList list(long id, long ownerId, String name) {
        return new TodoList(ListId.of(id), UserId.of(ownerId), ListName.of(name));
    }
}
