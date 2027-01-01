package com.payamdivsalar.todo.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.payamdivsalar.todo.infrastructure.InMemoryTodoListRepository;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.ListService;
import com.payamdivsalar.todo.service.OverdueService;
import com.payamdivsalar.todo.service.Session;
import com.payamdivsalar.todo.service.TaskService;
import com.payamdivsalar.todo.testsupport.FailingTodoListRepository;
import com.payamdivsalar.todo.testsupport.FailingTodoListRepository.Operation;
import com.payamdivsalar.todo.testsupport.FailingUserRepository;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ConsoleAppDataAccessTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-10T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void dataAccessFailureShowsSeparatePersianMessageAndKeepsRunning() {
        Session session = new Session();
        InMemoryUserRepository userDelegate = new InMemoryUserRepository();
        AuthService auth = new AuthService(userDelegate, new Pbkdf2PasswordHasher(1_000), session);
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        lists.failOn(Operation.FIND_ALL_BY_OWNER);
        String output = run(
                auth,
                new ListService(lists, session),
                new TaskService(lists, session, CLOCK),
                new OverdueService(lists, session, CLOCK),
                "1\nalice\nsecret123\n2\nalice\nsecret123\n2\n9\n0\n");

        assertTrue(output.contains(Messages.DATA_ACCESS_ERROR));
        assertEquals(2, count(output, Messages.DATA_ACCESS_ERROR));
        assertTrue(output.contains(Messages.GOODBYE));
        assertEquals(3, count(output, Messages.USER_MENU_TITLE));
        assertFalse(output.contains("Simulated failure"));
    }

    @Test
    void authDataAccessFailureDoesNotLookLikeInvalidCredentialsOrTakenUsername() {
        Session session = new Session();
        FailingUserRepository users = new FailingUserRepository(new InMemoryUserRepository());
        AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(1_000), session);
        users.failOn(FailingUserRepository.Operation.FIND_BY_USERNAME);
        FailingTodoListRepository lists = new FailingTodoListRepository(new InMemoryTodoListRepository());
        String output = run(
                auth,
                new ListService(lists, session),
                new TaskService(lists, session, CLOCK),
                new OverdueService(lists, session, CLOCK),
                "1\nalice\nsecret123\n2\nalice\nsecret123\n0\n");

        assertEquals(2, count(output, Messages.DATA_ACCESS_ERROR));
        assertFalse(output.contains(Messages.USERNAME_TAKEN));
        assertFalse(output.contains(Messages.LOGIN_FAILED));
        assertEquals(3, count(output, Messages.GUEST_MENU_TITLE));
        assertTrue(output.contains(Messages.GOODBYE));
    }

    private static String run(
            AuthService auth,
            ListService lists,
            TaskService tasks,
            OverdueService overdue,
            String script) {
        ByteArrayInputStream in = new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new ConsoleApp(auth, lists, tasks, overdue, new InputReader(in), out).run();
        out.flush();
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static int count(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}
