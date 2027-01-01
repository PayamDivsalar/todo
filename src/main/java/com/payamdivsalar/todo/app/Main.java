package com.payamdivsalar.todo.app;

import com.payamdivsalar.todo.infrastructure.InMemoryTodoListRepository;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.ListService;
import com.payamdivsalar.todo.service.OverdueService;
import com.payamdivsalar.todo.service.Session;
import com.payamdivsalar.todo.service.TaskService;
import com.payamdivsalar.todo.service.repository.TodoListRepository;
import com.payamdivsalar.todo.service.repository.UserRepository;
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
        Clock clock = Clock.systemDefaultZone();
        Session session = new Session();

        UserRepository userRepository = new InMemoryUserRepository();
        TodoListRepository todoListRepository = new InMemoryTodoListRepository();

        AuthService authService = new AuthService(
                userRepository, new Pbkdf2PasswordHasher(), session);
        ListService listService = new ListService(todoListRepository, session);
        TaskService taskService = new TaskService(todoListRepository, session, clock);
        OverdueService overdueService = new OverdueService(todoListRepository, session, clock);

        ConsoleApp app = new ConsoleApp(
                authService, listService, taskService, overdueService, input, out);
        app.run();
    }
}
