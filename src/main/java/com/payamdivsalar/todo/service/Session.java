package com.payamdivsalar.todo.service;

import com.payamdivsalar.todo.model.User;
import com.payamdivsalar.todo.model.UserId;
import java.util.Optional;

public final class Session {
    private User currentUser;

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public Optional<User> currentUser() {
        return Optional.ofNullable(currentUser);
    }

    public Optional<UserId> currentUserId() {
        return currentUser().map(User::getId);
    }

    public void login(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User is required");
        }
        this.currentUser = user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public UserId requireUserId() {
        if (currentUser == null) {
            throw new IllegalStateException("Not logged in");
        }
        return currentUser.getId();
    }
}
