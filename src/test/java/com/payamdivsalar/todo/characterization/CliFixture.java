package com.payamdivsalar.todo.characterization;

import com.payamdivsalar.todo.infrastructure.InMemoryTodoListRepository;
import com.payamdivsalar.todo.infrastructure.InMemoryUserRepository;
import com.payamdivsalar.todo.infrastructure.Pbkdf2PasswordHasher;
import com.payamdivsalar.todo.service.AuthService;
import com.payamdivsalar.todo.service.ListService;
import com.payamdivsalar.todo.service.OverdueService;
import com.payamdivsalar.todo.service.Session;
import com.payamdivsalar.todo.service.TaskService;
import com.payamdivsalar.todo.ui.ConsoleApp;
import com.payamdivsalar.todo.ui.InputReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Characterization harness around the console application.
 * Only this wiring changes when production classes are refactored.
 */
final class CliFixture {
    static final LocalDate DEFAULT_TODAY = LocalDate.of(2027, 1, 10);

    private final Session session = new Session();
    private final AuthService auth = new AuthService(
            new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1_000), session);
    private final InMemoryTodoListRepository todoLists = new InMemoryTodoListRepository();
    private final MutableClock clock;
    private final ListService lists;
    private final TaskService tasks;
    private final OverdueService overdue;

    CliFixture() {
        this(DEFAULT_TODAY);
    }

    CliFixture(LocalDate today) {
        this.clock = new MutableClock(today);
        this.lists = new ListService(todoLists, session);
        this.tasks = new TaskService(todoLists, session, clock);
        this.overdue = new OverdueService(todoLists, session, clock);
    }

    void setDate(LocalDate date) {
        clock.setDate(date);
    }

    String run(String script) {
        ByteArrayInputStream in = new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new ConsoleApp(auth, lists, tasks, overdue, new InputReader(in), out).run();
        out.flush();
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone = ZoneOffset.UTC;

        private MutableClock(LocalDate date) {
            this.instant = date.atStartOfDay(zone).toInstant();
        }

        private void setDate(LocalDate date) {
            this.instant = date.atStartOfDay(zone).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId otherZone) {
            return Clock.fixed(instant, otherZone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
