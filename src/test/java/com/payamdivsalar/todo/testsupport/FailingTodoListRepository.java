package com.payamdivsalar.todo.testsupport;

import com.payamdivsalar.todo.model.ListId;
import com.payamdivsalar.todo.model.TodoList;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.service.repository.DataAccessException;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Test double that delegates to a real repository and can simulate storage
 * failures for selected operations.
 */
public final class FailingTodoListRepository implements TodoListRepository {
    public enum Operation {
        FIND_BY_ID, FIND_ALL_BY_OWNER, SAVE, DELETE_BY_ID
    }

    private final TodoListRepository delegate;
    private final Set<Operation> failing = EnumSet.noneOf(Operation.class);

    public FailingTodoListRepository(TodoListRepository delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    public FailingTodoListRepository failOn(Operation... operations) {
        for (Operation operation : operations) {
            failing.add(Objects.requireNonNull(operation, "operation"));
        }
        return this;
    }

    public FailingTodoListRepository clearFailures() {
        failing.clear();
        return this;
    }

    private void check(Operation operation) {
        if (failing.contains(operation)) {
            throw new DataAccessException("Simulated failure: " + operation);
        }
    }

    @Override
    public Optional<TodoList> findById(ListId id) {
        check(Operation.FIND_BY_ID);
        return delegate.findById(id);
    }

    @Override
    public List<TodoList> findAllByOwner(UserId ownerId) {
        check(Operation.FIND_ALL_BY_OWNER);
        return delegate.findAllByOwner(ownerId);
    }

    @Override
    public void save(TodoList list) {
        check(Operation.SAVE);
        delegate.save(list);
    }

    @Override
    public void deleteById(ListId id) {
        check(Operation.DELETE_BY_ID);
        delegate.deleteById(id);
    }
}
