package com.payamdivsalar.todo.model;

import java.util.Objects;

public final class UserId {
    private final long value;

    private UserId(long value) {
        this.value = value;
    }

    public static UserId of(long value) {
        return new UserId(value);
    }

    public long value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof UserId that && value == that.value;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return Long.toString(value);
    }
}
