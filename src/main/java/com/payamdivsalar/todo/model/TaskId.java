package com.payamdivsalar.todo.model;

import java.util.Objects;

public final class TaskId implements Comparable<TaskId> {
    private final long value;

    private TaskId(long value) {
        this.value = value;
    }

    public static TaskId of(long value) {
        return new TaskId(value);
    }

    public long value() {
        return value;
    }

    @Override
    public int compareTo(TaskId other) {
        return Long.compare(value, other.value);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TaskId that && value == that.value;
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
