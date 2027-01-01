package com.payamdivsalar.todo.testsupport;

import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.Username;
import com.payamdivsalar.todo.service.repository.DataAccessException;
import com.payamdivsalar.todo.service.repository.UserRepository;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Test double that delegates to a real repository and can simulate storage
 * failures for selected operations.
 */
public final class FailingUserRepository implements UserRepository {
    public enum Operation {
        FIND_BY_USERNAME, SAVE
    }

    private final UserRepository delegate;
    private final Set<Operation> failing = EnumSet.noneOf(Operation.class);

    public FailingUserRepository(UserRepository delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    public FailingUserRepository failOn(Operation... operations) {
        for (Operation operation : operations) {
            failing.add(Objects.requireNonNull(operation, "operation"));
        }
        return this;
    }

    public FailingUserRepository clearFailures() {
        failing.clear();
        return this;
    }

    private void check(Operation operation) {
        if (failing.contains(operation)) {
            throw new DataAccessException("Simulated failure: " + operation);
        }
    }

    @Override
    public Optional<User> findByUsername(Username username) {
        check(Operation.FIND_BY_USERNAME);
        return delegate.findByUsername(username);
    }

    @Override
    public void save(User user) {
        check(Operation.SAVE);
        delegate.save(user);
    }
}
