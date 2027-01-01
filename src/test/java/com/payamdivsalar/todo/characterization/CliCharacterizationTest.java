package com.payamdivsalar.todo.characterization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class CliCharacterizationTest {

    @Test
    void us01RegisterAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "  payam  ", "secret123",
                "1", "", "secret123",
                "1", "payam", "",
                "1", "ali", "1234567",
                "1", "  payam  ", "otherpass",
                "1", "Payam", "secret123",
                "0"));
        assertGolden("us01_register", output);
    }

    @Test
    void us02LoginAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "payam", "secret123",
                "2", "  payam  ", "secret123",
                "10",
                "2", "payam", "wrong-pass",
                "2", "nobody", "secret123",
                "0"));
        assertGolden("us02_login", output);
    }

    @Test
    void us03LogoutAndRelogin() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "10",
                "2", "alice", "wrong",
                "2", "alice", "secret123",
                "10",
                "0"));
        assertGolden("us03_logout", output);
    }

    @Test
    void us04CreateListAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "  Work  ",
                "1", "Work",
                "1", "",
                "1", "x".repeat(41),
                "1", "x".repeat(40),
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "1", "Work",
                "0"));
        assertGolden("us04_create_list", output);
    }

    @Test
    void us05ViewListsAndEmptyList() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "2",
                "1", "Work",
                "2",
                "1", "Second",
                "4", "1", "t1", "1", "",
                "4", "1", "t2", "2", "",
                "4", "1", "t3", "3", "",
                "7", "1", "2",
                "2",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "2",
                "0"));
        assertGolden("us05_view_lists", output);
    }

    @Test
    void us06DeleteListAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Empty",
                "3", "1",
                "1", "Empty",
                "3", "999",
                "1", "Busy",
                "4", "3", "task", "1", "",
                "3", "3",
                "7", "1", "2",
                "3", "3",
                "8", "1", "1",
                "3", "3",
                "1", "Secret",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "3", "4",
                "0"));
        assertGolden("us06_delete_list", output);
    }

    @Test
    void us07AddTaskAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "  Buy milk  ", "2", "2030-01-01",
                "4", "1", "Same", "1", "",
                "4", "1", "Same", "3", "",
                "4", "1", "", "1", "",
                "4", "1", "x".repeat(81), "1", "",
                "4", "1", "Any", "9",
                "4", "1", "Bad", "1", "2020-01-01",
                "4", "1", "Bad", "1", "2027-02-30",
                "4", "1", "Bad", "1", "2027-1-1",
                "4", "999", "Missing", "1", "",
                "1", "Empty",
                "5", "2",
                "4", "1", "After rejects", "2", "2027-01-10",
                "5", "1",
                "0"));
        assertGolden("us07_add_task", output);
    }

    @Test
    void us08ViewTasksAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "1", "Empty",
                "4", "1", "Buy milk", "2", "2030-01-01",
                "4", "1", "No due", "3", "",
                "7", "2", "2",
                "5", "1",
                "5", "2",
                "5", "999",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "5", "1",
                "0"));
        assertGolden("us08_view_tasks", output);
    }

    @Test
    void us09EditTaskAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "Old", "1", "2030-01-01",
                "4", "1", "Done task", "1", "",
                "7", "2", "2",
                "6", "1", "  New  ", "3", "2030-01-05",
                "5", "1",
                "6", "1", "", "", "-",
                "5", "1",
                "6", "1", "", "", "",
                "5", "1",
                "6", "1", "x".repeat(81), "3", "2030-01-06",
                "5", "1",
                "6", "1", "", "9",
                "5", "1",
                "6", "1", "Changed", "2", "2020-01-01",
                "5", "1",
                "6", "2", "X", "1", "",
                "6", "999", "X", "1", "",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "6", "1", "Changed", "1", "",
                "0"));
        assertGolden("us09_edit_task", output);
    }

    @Test
    void us09bEditKeepsUnchangedPastDueDateWithClock() throws IOException {
        CliFixture fixture = new CliFixture(java.time.LocalDate.of(2027, 1, 1));
        fixture.run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "Task", "1", "2027-01-05",
                "0"));
        fixture.setDate(CliFixture.DEFAULT_TODAY);
        String output = fixture.run(script(
                "6", "1", "Renamed", "", "",
                "5", "1",
                "6", "1", "", "", "2027-01-09",
                "5", "1",
                "0"));
        assertGolden("us09b_edit_past_due_clock", output);
    }

    @Test
    void us10ChangeStatusAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "one", "1", "",
                "4", "1", "two", "1", "",
                "7", "1", "2",
                "2",
                "5", "1",
                "7", "1", "1",
                "2",
                "7", "1", "1",
                "2",
                "7", "1", "9",
                "7", "999", "2",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "7", "1", "2",
                "0"));
        assertGolden("us10_change_status", output);
    }

    @Test
    void us11DeleteTaskAndAlternatives() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Work",
                "4", "1", "First", "1", "",
                "4", "1", "Second", "1", "",
                "4", "1", "Third", "1", "",
                "8", "1", "2",
                "5", "1",
                "8", "1", "9",
                "5", "1",
                "8", "1", "1",
                "5", "1",
                "7", "2", "2",
                "8", "2", "2",
                "5", "1",
                "8", "2", "1",
                "5", "1",
                "8", "999", "1",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "8", "3", "1",
                "8", "3", "2",
                "0"));
        assertGolden("us11_delete_task", output);
    }

    @Test
    void us12OverdueReportWithMovableClock() throws IOException {
        CliFixture fixture = new CliFixture(java.time.LocalDate.of(2027, 1, 1));
        fixture.run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "1", "Alpha",
                "1", "Beta",
                "4", "1", "old", "3", "2027-01-05",
                "4", "2", "mid", "1", "2027-01-08",
                "4", "1", "tie", "2", "2027-01-08",
                "4", "2", "done-old", "1", "2027-01-02",
                "7", "4", "2",
                "4", "1", "today", "1", "2027-01-10",
                "4", "2", "future", "1", "2027-01-12",
                "4", "1", "no-due", "1", "",
                "10",
                "1", "bob", "secret123",
                "2", "bob", "secret123",
                "1", "Gamma",
                "4", "3", "bob-old", "1", "2027-01-03",
                "10",
                "2", "alice", "secret123",
                "0"));
        fixture.setDate(CliFixture.DEFAULT_TODAY);
        String output = fixture.run(script(
                "9",
                "10",
                "2", "bob", "secret123",
                "9",
                "0"));
        assertGolden("us12_overdue", output);
    }

    @Test
    void us12bNoOverdueAndDueTodayNotOverdue() throws IOException {
        String output = new CliFixture().run(script(
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "9",
                "1", "Work",
                "4", "1", "today", "1", "2027-01-10",
                "4", "1", "future", "1", "2027-01-11",
                "4", "1", "none", "1", "",
                "9",
                "0"));
        assertGolden("us12b_overdue_empty", output);
    }

    @Test
    void crossInvalidMenuAndIds() throws IOException {
        String output = new CliFixture().run(script(
                "abc", "",
                "1", "alice", "secret123",
                "2", "alice", "secret123",
                "3", "abc",
                "5", "",
                "4", "xyz",
                "6", "abc",
                "7", "abc",
                "8", "abc",
                "0"));
        assertGolden("cross_invalid_menu_and_ids", output);
    }

    @Test
    void crossEndOfInputImmediate() throws IOException {
        String output = new CliFixture().run("");
        assertGolden("cross_eof_immediate", output);
    }

    @Test
    void crossEndOfInputAtPassword() throws IOException {
        String output = new CliFixture().run("1\nalice");
        assertGolden("cross_eof_password", output);
    }

    @Test
    void crossEndOfInputMidOperation() throws IOException {
        CliFixture fixture = new CliFixture();
        fixture.run("1\nalice\nsecret123\n2\nalice\nsecret123\n0\n");
        String output = fixture.run("1");
        assertGolden("cross_eof_mid_operation", output);
    }

    @Test
    void crossPersianUtf8() throws IOException {
        String output = new CliFixture().run(script(
                "1", "  کاربر  ", "رمزعبور123",
                "2", "کاربر", "رمزعبور123",
                "1", "کارها",
                "4", "1", "خرید شیر", "2", "",
                "5", "1",
                "10",
                "0"));
        assertGolden("cross_persian_utf8", output);
    }

    private static String script(String... lines) {
        return String.join("\n", lines) + "\n";
    }

    private static void assertGolden(String name, String actual) throws IOException {
        String resource = "/characterization/" + name + ".txt";
        try (InputStream in = CliCharacterizationTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, "Missing golden file: " + resource);
            String expected = new String(in.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("\r\n", "\n");
            assertEquals(expected, actual, "CLI output changed for scenario " + name);
        }
    }
}
