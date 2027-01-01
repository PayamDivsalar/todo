package com.payamdivsalar.todo.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Objects;

public final class DueDate implements Comparable<DueDate> {
    private static final DateTimeFormatter STRICT_DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final LocalDate value;

    private DueDate(LocalDate value) {
        this.value = value;
    }

    public static DueDate of(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Due date is required");
        }
        return new DueDate(date);
    }

    public static DueDate parseNew(String text, LocalDate today) {
        if (text == null || today == null) {
            throw new IllegalArgumentException("Due date is invalid");
        }
        String trimmed = text.strip();
        LocalDate parsed;
        try {
            parsed = LocalDate.parse(trimmed, STRICT_DATE);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Due date must be a real date in yyyy-MM-dd format", ex);
        }
        if (parsed.isBefore(today)) {
            throw new IllegalArgumentException("Due date cannot be before today");
        }
        return new DueDate(parsed);
    }

    public LocalDate value() {
        return value;
    }

    public boolean isBefore(LocalDate date) {
        return value.isBefore(date);
    }

    @Override
    public int compareTo(DueDate other) {
        return value.compareTo(other.value);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DueDate that && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
