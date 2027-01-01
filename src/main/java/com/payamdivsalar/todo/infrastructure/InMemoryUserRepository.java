package com.payamdivsalar.todo.infrastructure;

import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.model.Username;
import com.payamdivsalar.todo.service.repository.UserRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * In-memory {@link UserRepository}. Users are immutable, so stored instances
 * can be shared safely without defensive copies.
 */
public final class InMemoryUserRepository implements UserRepository {
    private final Map<UserId, User> usersById = new LinkedHashMap<>();

    @Override
    public Optional<User> findByUsername(Username username) {
        Objects.requireNonNull(username, "username");
        for (User user : usersById.values()) {
            if (user.getUsername().equals(username)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    @Override
    public void save(User user) {
        Objects.requireNonNull(user, "user");
        usersById.put(user.getId(), user);
    }
}
