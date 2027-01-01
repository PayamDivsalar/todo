package com.payamdivsalar.todo.app;

import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.Session;
import com.payamdivsalar.todo.service.TodoService;
import com.payamdivsalar.todo.ui.ConsoleApp;
import com.payamdivsalar.todo.ui.InputReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        InputReader input = new InputReader(System.in);
        Session session = new Session();
        AuthService authService = new AuthService(
                new InMemoryUserRepository(), new Pbkdf2PasswordHasher(), session);
        TodoService todoService = new TodoService(session, Clock.systemDefaultZone());
        ConsoleApp app = new ConsoleApp(authService, todoService, input, out);
        app.run();
    }
}
