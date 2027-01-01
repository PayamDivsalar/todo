package com.payamdivsalar.todo.model;

import java.util.Objects;

public final class TaskTitle {
    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 80;

    private final String value;

    private TaskTitle(String value) {
        this.value = value;
    }

    public static TaskTitle of(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Task title is required");
        }
        String trimmed = raw.strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException("Task title must be between 1 and 80 characters");
        }
        return new TaskTitle(trimmed);
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TaskTitle that && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
