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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ConsoleAppTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);

    @Test
    void guestMenuCanExitCleanly() {
        String output = new Fixture().run(input("0"));

        assertTrue(output.contains(Messages.GUEST_MENU_TITLE));
        assertTrue(output.contains(Messages.MENU_REGISTER));
        assertTrue(output.contains(Messages.GOODBYE));
        assertFalse(output.contains(Messages.END_OF_INPUT));
    }

    @Test
    void registerLoginAndLogoutFlowUsesGuestAndUserMenus() {
        String output = new Fixture().run(input(
                "1", "  alice  ", "secret123",
                "2", "alice", "secret123",
                "10",
                "0"));

        assertTrue(output.contains(Messages.REGISTER_SUCCESS));
        assertTrue(output.contains(Messages.welcome("alice")));
        assertTrue(output.contains(Messages.USER_MENU_TITLE));
        assertTrue(output.contains(Messages.LOGOUT_SUCCESS));
        assertTrue(output.contains(Messages.GUEST_MENU_TITLE));
        assertTrue(output.indexOf(Messages.LOGOUT_SUCCESS) < output.lastIndexOf(Messages.GUEST_MENU_TITLE));
    }

    @Test
    void registrationShowsAllAlternativePathMessages() {
        String output = new Fixture().run(input(
                "1", "   ", "secret123",
                "1", "alice", "1234567",
                "1", "alice", "secret123",
                "1", "  alice  ", "otherpass",
                "0"));

        assertTrue(output.contains(Messages.REQUIRED_FIELD));
        assertTrue(output.contains(Messages.PASSWORD_TOO_SHORT));
        assertEquals(1, count(output, Messages.REGISTER_SUCCESS));
        assertTrue(output.contains(Messages.USERNAME_TAKEN));
    }

    @Test
    void loginFailureShowsMessageAndStaysGuest() {
        String output = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "wrong-pass",
                "2", "nobody", "secret123",
                "2", "alice", "secret123",
                "10", "0"));

        assertEquals(2, count(output, Messages.LOGIN_FAILED));
        assertTrue(output.contains(Messages.welcome("alice")));
        assertTrue(count(output, Messages.GUEST_MENU_TITLE) >= 3);
    }

    @Test
    void listMenusCoverCreateViewAndDeletePaths() {
        String output = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "2",
                "1", "  Work  ",
                "1", "Work",
                "1", "x".repeat(41),
                "2",
                "3", "abc",
                "3", "999",
                "3", "1",
                "2",
                "0"));

        assertTrue(output.contains(Messages.NO_LISTS));
        assertTrue(output.contains(Messages.LIST_CREATED_PREFIX + "1"));
        assertTrue(output.contains(Messages.LIST_NAME_TAKEN));
        assertTrue(output.contains(Messages.INVALID_LIST_NAME));
        assertTrue(output.contains(Messages.LISTS_HEADER));
        assertTrue(output.contains("شناسه: 1 | نام: Work | کارهای باقی‌مانده: 0"));
        assertTrue(output.contains(Messages.INVALID_ID));
        assertTrue(output.contains(Messages.NOT_FOUND));
        assertTrue(output.contains(Messages.LIST_DELETED));
        assertEquals(2, count(output, Messages.NO_LISTS));
    }

    @Test
    void taskMenusAddAndViewTasksWithMenuNumbersAndNoDueDateText() {
        String output = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "  Buy milk  ", "2", "2027-01-15",
                "4", "1", "No due", "3", "",
                "4", "1", "", "1", "",
                "4", "1", "Bad priority", "9",
                "4", "1", "Bad date", "1", "2027-01-09",
                "5", "1",
                "1", "Empty",
                "5", "2",
                "5", "99",
                "0"));

        assertTrue(output.contains(Messages.TASK_ADDED_PREFIX + "1"));
        assertTrue(output.contains(Messages.TASK_ADDED_PREFIX + "2"));
        assertTrue(output.contains(Messages.INVALID_TITLE));
        assertTrue(output.contains(Messages.INVALID_PRIORITY));
        assertTrue(output.contains(Messages.INVALID_DUE_DATE));
        assertTrue(output.contains(
                "شناسه: 1 | عنوان: Buy milk | اولویت: متوسط | مهلت: 2027-01-15 | وضعیت: انجام‌نشده"));
        assertTrue(output.contains(
                "شناسه: 2 | عنوان: No due | اولویت: زیاد | مهلت: بدون مهلت | وضعیت: انجام‌نشده"));
        assertTrue(output.contains(Messages.NO_TASKS));
        assertTrue(output.contains(Messages.NOT_FOUND));
    }

    @Test
    void editMenuAppliesChangesRemovesDueDateAndRejectsAtomically() {
        String output = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "Old", "1", "2027-01-15",
                "4", "1", "Done task", "1", "",
                "7", "2", "2",
                "6", "1", "  New  ", "3", "2027-01-20",
                "5", "1",
                "6", "1", "", "", "-",
                "5", "1",
                "6", "1", "Changed", "2", "2026-01-01",
                "5", "1",
                "6", "2", "X", "1", "",
                "6", "999", "X", "1", "",
                "0"));

        assertEquals(2, count(output, Messages.TASK_EDITED));
        assertTrue(output.contains(
                "شناسه: 1 | عنوان: New | اولویت: زیاد | مهلت: 2027-01-20 | وضعیت: انجام‌نشده"));
        assertTrue(output.contains(
                "شناسه: 1 | عنوان: New | اولویت: زیاد | مهلت: بدون مهلت | وضعیت: انجام‌نشده"));
        assertEquals(1, count(output, Messages.INVALID_DUE_DATE));
        assertTrue(output.contains(Messages.TASK_DONE));
        assertTrue(output.contains(Messages.NOT_FOUND));
        assertFalse(output.contains("عنوان: Changed"));
        assertEquals(2, count(output, "عنوان: New | اولویت: زیاد | مهلت: بدون مهلت"));
    }

    @Test
    void statusMenuChangesBothWaysUpdatesCountsAndRejectsSameStatus() {
        String output = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "Task", "1", "",
                "7", "1", "2",
                "2",
                "5", "1",
                "7", "1", "1",
                "2",
                "7", "1", "1",
                "7", "1", "abc",
                "7", "999", "2",
                "0"));

        assertEquals(2, count(output, Messages.STATUS_CHANGED));
        assertTrue(output.contains("وضعیت: انجام‌شده"));
        assertTrue(output.contains("کارهای باقی‌مانده: 0"));
        assertTrue(output.contains("کارهای باقی‌مانده: 1"));
        assertTrue(output.contains(Messages.SAME_STATUS));
        assertTrue(output.contains(Messages.INVALID_STATUS));
        assertTrue(output.contains(Messages.NOT_FOUND));
    }

    @Test
    void deleteMenuNeedsConfirmationAndHandlesCancelInvalidAnswerAndDoneTask() {
        String output = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "First", "1", "",
                "4", "1", "Second", "1", "",
                "8", "1", "2",
                "5", "1",
                "8", "1", "9",
                "5", "1",
                "8", "1", "1",
                "5", "1",
                "7", "2", "2",
                "8", "2", "1",
                "5", "1",
                "8", "999", "1",
                "0"));

        assertTrue(output.contains(Messages.DELETION_CANCELLED));
        assertTrue(output.contains(Messages.INVALID_CONFIRMATION));
        assertEquals(2, count(output, "عنوان: First"));
        assertEquals(2, count(output, Messages.TASK_DELETED));
        assertTrue(output.contains("عنوان: Second"));
        assertTrue(output.contains(Messages.NO_TASKS));
        assertTrue(output.contains(Messages.NOT_FOUND));
    }

    @Test
    void overdueMenuShowsSortedOwnTasksWithListNamesAndEmptyMessage() {
        Fixture fixture = new Fixture(LocalDate.of(2027, 1, 1));
        fixture.run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Alpha",
                "1", "Beta",
                "4", "1", "old", "3", "2027-01-05",
                "4", "2", "mid", "1", "2027-01-08",
                "4", "1", "today", "2", "2027-01-10",
                "0"));

        fixture.clock.setDate(TODAY);
        String output = fixture.run(input("9", "0"));

        assertTrue(output.contains(Messages.OVERDUE_HEADER));
        assertTrue(output.contains(
                "شناسه: 1 | عنوان: old | اولویت: زیاد | مهلت: 2027-01-05 | وضعیت: انجام‌نشده | فهرست: Alpha"));
        assertTrue(output.contains(
                "شناسه: 2 | عنوان: mid | اولویت: کم | مهلت: 2027-01-08 | وضعیت: انجام‌نشده | فهرست: Beta"));
        assertFalse(output.contains("عنوان: today"));
        assertTrue(output.indexOf("عنوان: old") < output.indexOf("عنوان: mid"));

        String emptyOutput = new Fixture().run(input(
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "9", "0"));
        assertTrue(emptyOutput.contains(Messages.NO_OVERDUE));
    }

    @Test
    void invalidInputAndEndOfInputNeverCrash() {
        String badMenu = new Fixture().run(input("abc", "", "0"));
        assertEquals(2, count(badMenu, Messages.INVALID_MENU_CHOICE));
        assertTrue(badMenu.contains(Messages.GOODBYE));

        String eofAtMenu = new Fixture().run("");
        assertTrue(eofAtMenu.contains(Messages.END_OF_INPUT));

        String eofAtPassword = new Fixture().run(input("1", "alice"));
        assertTrue(eofAtPassword.contains(Messages.END_OF_INPUT));
        assertFalse(eofAtPassword.contains(Messages.REGISTER_SUCCESS));

        String badIds = new Fixture().run(input(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "3", "abc",
                "5", "",
                "0"));
        assertEquals(2, count(badIds, Messages.INVALID_ID));

        String eofMidOperation = new Fixture().run(
                input("1", "alice", "secret123", "2", "alice", "secret123", "1"));
        assertTrue(eofMidOperation.contains(Messages.END_OF_INPUT));
        assertTrue(eofMidOperation.contains(Messages.PROMPT_LIST_NAME));
    }

    @Test
    void consoleReadsAndWritesPersianUtf8Text() {
        String output = new Fixture().run(input(
                "1", "  کاربر  ", "رمزعبور123",
                "2", "کاربر", "رمزعبور123",
                "0"));

        assertTrue(output.contains(Messages.REGISTER_SUCCESS));
        assertTrue(output.contains(Messages.welcome("کاربر")));
    }

    private static String input(String... lines) {
        return String.join("\n", lines) + "\n";
    }

    private static int count(String text, String needle) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private static final class Fixture {
        private final Session session = new Session();
        private final AuthService auth = new AuthService(
                new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1_000), session);
        private final InMemoryTodoListRepository todoLists = new InMemoryTodoListRepository();
        private final MutableClock clock;
        private final ListService lists;
        private final TaskService tasks;
        private final OverdueService overdue;

        Fixture() {
            this(TODAY);
        }

        Fixture(LocalDate today) {
            this.clock = new MutableClock(today);
            this.lists = new ListService(todoLists, session);
            this.tasks = new TaskService(todoLists, session, clock);
            this.overdue = new OverdueService(todoLists, session, clock);
        }

        String run(String script) {
            ByteArrayInputStream in = new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
            new ConsoleApp(auth, lists, tasks, overdue, new InputReader(in), out).run();
            out.flush();
            return bytes.toString(StandardCharsets.UTF_8);
        }
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone = ZoneOffset.UTC;

        MutableClock(LocalDate date) {
            this.instant = date.atStartOfDay(zone).toInstant();
        }

        void setDate(LocalDate date) {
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
