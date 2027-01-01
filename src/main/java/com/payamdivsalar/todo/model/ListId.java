package com.payamdivsalar.todo.model;

import java.util.Objects;

public final class ListId {
    private final long value;

    private ListId(long value) {
        this.value = value;
    }

    public static ListId of(long value) {
        return new ListId(value);
    }

    public long value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ListId that && value == that.value;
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
