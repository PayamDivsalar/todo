package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.UserId;
import java.util.Optional;

public final class Session {
    private UserId currentUserId;

    public boolean isLoggedIn() {
        return currentUserId != null;
    }

    public Optional<UserId> currentUserId() {
        return Optional.ofNullable(currentUserId);
    }

    public void login(UserId userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required");
        }
        this.currentUserId = userId;
    }

    public void logout() {
        this.currentUserId = null;
    }

    public UserId requireUserId() {
        if (currentUserId == null) {
            throw new IllegalStateException("Not logged in");
        }
        return currentUserId;
    }
}
