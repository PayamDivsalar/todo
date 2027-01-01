package com.payamdivsalar.todo.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.Month;
import org.junit.jupiter.api.Test;

class ValueObjectsTest {
    private static final LocalDate TODAY = LocalDate.of(2027, Month.JANUARY, 1);

    @Test
    void usernameIsTrimmedAndComparedByValue() {
        Username first = Username.of("  payam  ");
        Username second = Username.of("payam");

        assertEquals("payam", first.value());
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals("payam", first.toString());
    }

    @Test
    void usernameRejectsNullAndBlank() {
        assertThrows(IllegalArgumentException.class, () -> Username.of(null));
        assertThrows(IllegalArgumentException.class, () -> Username.of("   "));
    }

    @Test
    void passwordHashRequiresValueAndHidesItInToString() {
        PasswordHash hash = PasswordHash.of("stored-hash");

        assertEquals("stored-hash", hash.value());
        assertFalse(hash.toString().contains("stored-hash"));
        assertThrows(IllegalArgumentException.class, () -> PasswordHash.of(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordHash.of("  "));
    }

    @Test
    void listNameAllowsOneToFortyCodePointsAfterTrim() {
        assertEquals("a", ListName.of("  a  ").value());
        assertEquals("x".repeat(40), ListName.of("x".repeat(40)).value());
        assertThrows(IllegalArgumentException.class, () -> ListName.of("   "));
        assertThrows(IllegalArgumentException.class, () -> ListName.of("x".repeat(41)));
        assertThrows(IllegalArgumentException.class, () -> ListName.of(null));
    }

    @Test
    void listNameCountsUnicodeCodePoints() {
        String fortyEmoji = "\uD83D\uDE00".repeat(40);
        assertEquals(fortyEmoji, ListName.of(fortyEmoji).value());
        assertThrows(IllegalArgumentException.class, () -> ListName.of(fortyEmoji + "x"));
    }

    @Test
    void taskTitleAllowsOneToEightyCodePointsAfterTrim() {
        assertEquals("title", TaskTitle.of("  title  ").value());
        assertEquals("t".repeat(80), TaskTitle.of("t".repeat(80)).value());
        assertThrows(IllegalArgumentException.class, () -> TaskTitle.of("   "));
        assertThrows(IllegalArgumentException.class, () -> TaskTitle.of("t".repeat(81)));
        assertThrows(IllegalArgumentException.class, () -> TaskTitle.of(null));
    }

    @Test
    void dueDateParsesRealDatesFromTodayOrLater() {
        assertEquals(TODAY, DueDate.parseNew("2027-01-01", TODAY).value());
        assertEquals(LocalDate.of(2027, 2, 28), DueDate.parseNew(" 2027-02-28 ", TODAY).value());
        assertEquals(LocalDate.of(2028, 2, 29), DueDate.parseNew("2028-02-29", TODAY).value());
    }

    @Test
    void dueDateRejectsPastAndInvalidDatesStrictly() {
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("2026-12-31", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("2027-02-29", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("2027-02-30", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("2027-13-01", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("2027-1-1", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("tomorrow", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew("", TODAY));
        assertThrows(IllegalArgumentException.class, () -> DueDate.parseNew(null, TODAY));
    }

    @Test
    void dueDateOfRestoresStoredPastDatesAndCompares() {
        DueDate past = DueDate.of(LocalDate.of(2020, 1, 1));
        DueDate later = DueDate.of(LocalDate.of(2020, 1, 2));

        assertTrue(past.isBefore(TODAY));
        assertTrue(past.compareTo(later) < 0);
        assertEquals(LocalDate.of(2020, 1, 1), past.value());
        assertThrows(IllegalArgumentException.class, () -> DueDate.of(null));
    }

    @Test
    void priorityParsesOnlyTheThreePersianLabels() {
        assertEquals(Priority.LOW, Priority.parse("کم"));
        assertEquals(Priority.MEDIUM, Priority.parse(" متوسط "));
        assertEquals(Priority.HIGH, Priority.parse("زیاد"));
        assertEquals("کم", Priority.LOW.label());

        assertThrows(IllegalArgumentException.class, () -> Priority.parse("LOW"));
        assertThrows(IllegalArgumentException.class, () -> Priority.parse("urgent"));
        assertThrows(IllegalArgumentException.class, () -> Priority.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Priority.parse(null));
    }

    @Test
    void taskStatusLabelsAndIdOrdering() {
        assertEquals("انجام‌نشده", TaskStatus.PENDING.label());
        assertEquals("انجام‌شده", TaskStatus.DONE.label());
        assertTrue(TaskId.of(1).compareTo(TaskId.of(2)) < 0);
        assertEquals(TaskId.of(5), TaskId.of(5));
        assertEquals("5", TaskId.of(5).toString());
    }
}
