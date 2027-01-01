package com.payamdivsalar.todo.model;

import java.util.Objects;

public final class ListName {
    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 40;

    private final String value;

    private ListName(String value) {
        this.value = value;
    }

    public static ListName of(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("List name is required");
        }
        String trimmed = raw.strip();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException("List name must be between 1 and 40 characters");
        }
        return new ListName(trimmed);
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ListName that && value.equals(that.value);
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
