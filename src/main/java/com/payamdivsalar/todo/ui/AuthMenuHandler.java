package com.payamdivsalar.todo.ui;

import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.Result;
import java.util.Optional;

/** Console workflow for US1 (register), US2 (login) and US3 (logout). */
final class AuthMenuHandler {
    private final AuthService auth;
    private final ConsoleIO io;

    AuthMenuHandler(AuthService auth, ConsoleIO io) {
        if (auth == null || io == null) {
            throw new IllegalArgumentException("Auth service and console IO are required");
        }
        this.auth = auth;
        this.io = io;
    }

    void register() {
        Optional<String> username = io.promptLine(Messages.PROMPT_USERNAME);
        if (username.isEmpty()) {
            return;
        }
        Optional<String> password = io.promptLine(Messages.PROMPT_PASSWORD);
        if (password.isEmpty()) {
            return;
        }
        Result<?> result = auth.register(username.get(), password.get());
        if (result.isSuccess()) {
            io.println(Messages.REGISTER_SUCCESS);
        } else {
            io.printError(result.error());
        }
    }

    void login() {
        Optional<String> username = io.promptLine(Messages.PROMPT_USERNAME);
        if (username.isEmpty()) {
            return;
        }
        Optional<String> password = io.promptLine(Messages.PROMPT_PASSWORD);
        if (password.isEmpty()) {
            return;
        }
        Result<?> result = auth.login(username.get(), password.get());
        if (result.isSuccess()) {
            io.println(Messages.welcome(auth.currentUser().orElseThrow().getUsername().value()));
        } else {
            io.printError(result.error());
        }
    }

    void logout() {
        auth.logout();
        io.println(Messages.LOGOUT_SUCCESS);
    }
}
