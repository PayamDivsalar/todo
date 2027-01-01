package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.PasswordHash;
import com.payamdivsalar.todo.model.PasswordHasher;
import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.model.Username;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class AuthService {
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final Map<UserId, User> users = new LinkedHashMap<>();
    private final PasswordHasher hasher;
    private final Session session;
    private long nextUserId = 1;

    public AuthService(PasswordHasher hasher, Session session) {
        if (hasher == null || session == null) {
            throw new IllegalArgumentException("Hasher and session are required");
        }
        this.hasher = hasher;
        this.session = session;
    }

    public Result<User> register(String rawUsername, String rawPassword) {
        if (rawUsername == null || rawPassword == null
                || rawUsername.isBlank() || rawPassword.isBlank()) {
            return Result.failure(ErrorCode.REQUIRED_FIELD);
        }
        Username username;
        try {
            username = Username.of(rawUsername);
        } catch (IllegalArgumentException ex) {
            return Result.failure(ErrorCode.REQUIRED_FIELD);
        }
        if (findByUsername(username).isPresent()) {
            return Result.failure(ErrorCode.USERNAME_TAKEN);
        }
        if (rawPassword.codePointCount(0, rawPassword.length()) < MIN_PASSWORD_LENGTH) {
            return Result.failure(ErrorCode.PASSWORD_TOO_SHORT);
        }
        PasswordHash hash = hasher.hash(rawPassword);
        User user = new User(UserId.of(nextUserId++), username, hash);
        users.put(user.getId(), user);
        return Result.success(user);
    }

    public Result<User> login(String rawUsername, String rawPassword) {
        if (rawUsername == null || rawPassword == null) {
            return Result.failure(ErrorCode.INVALID_CREDENTIALS);
        }
        Username username;
        try {
            username = Username.of(rawUsername);
        } catch (IllegalArgumentException ex) {
            return Result.failure(ErrorCode.INVALID_CREDENTIALS);
        }
        Optional<User> found = findByUsername(username);
        if (found.isEmpty() || !found.get().authenticate(rawPassword, hasher)) {
            return Result.failure(ErrorCode.INVALID_CREDENTIALS);
        }
        session.login(found.get().getId());
        return Result.success(found.get());
    }

    public void logout() {
        session.logout();
    }

    public Optional<User> currentUser() {
        return session.currentUserId()
                .map(users::get);
    }

    private Optional<User> findByUsername(Username username) {
        for (User user : users.values()) {
            if (user.getUsername().equals(username)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }
}
