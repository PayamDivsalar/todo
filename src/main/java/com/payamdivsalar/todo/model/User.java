package com.payamdivsalar.todo.model;

public final class User {
    private final UserId id;
    private final Username username;
    private final PasswordHash passwordHash;

    public User(UserId id, Username username, PasswordHash passwordHash) {
        if (id == null || username == null || passwordHash == null) {
            throw new IllegalArgumentException("User fields are required");
        }
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public UserId getId() {
        return id;
    }

    public Username getUsername() {
        return username;
    }

    public boolean authenticate(String rawPassword, PasswordHasher hasher) {
        if (hasher == null) {
            throw new IllegalArgumentException("Password hasher is required");
        }
        return hasher.matches(rawPassword, passwordHash);
    }
}
