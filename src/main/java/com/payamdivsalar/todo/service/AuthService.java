package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.PasswordHash;
import com.payamdivsalar.todo.model.PasswordHasher;
import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.UserId;
import com.payamdivsalar.todo.model.Username;
import com.payamdivsalar.todo.service.repository.DataAccessException;
import com.payamdivsalar.todo.service.repository.UserRepository;
import java.util.Optional;

public final class AuthService {
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordHasher hasher;
    private final Session session;
    private long nextUserId = 1;

    public AuthService(UserRepository userRepository, PasswordHasher hasher, Session session) {
        if (userRepository == null || hasher == null || session == null) {
            throw new IllegalArgumentException("User repository, hasher and session are required");
        }
        this.userRepository = userRepository;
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
        Optional<User> existing;
        try {
            existing = userRepository.findByUsername(username);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        if (existing.isPresent()) {
            return Result.failure(ErrorCode.USERNAME_TAKEN);
        }
        if (rawPassword.codePointCount(0, rawPassword.length()) < MIN_PASSWORD_LENGTH) {
            return Result.failure(ErrorCode.PASSWORD_TOO_SHORT);
        }
        PasswordHash hash = hasher.hash(rawPassword);
        User user = new User(UserId.of(nextUserId), username, hash);
        try {
            userRepository.save(user);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        nextUserId++;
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
        Optional<User> found;
        try {
            found = userRepository.findByUsername(username);
        } catch (DataAccessException ex) {
            return Result.failure(ErrorCode.DATA_ACCESS_ERROR);
        }
        if (found.isEmpty() || !found.get().authenticate(rawPassword, hasher)) {
            return Result.failure(ErrorCode.INVALID_CREDENTIALS);
        }
        session.login(found.get());
        return Result.success(found.get());
    }

    public void logout() {
        session.logout();
    }

    public Optional<User> currentUser() {
        return session.currentUser();
    }
}
