package com.payamdivsalar.todo.service;

import java.util.Objects;

public final class Result<T> {
    private final boolean success;
    private final T value;
    private final ErrorCode error;

    private Result(boolean success, T value, ErrorCode error) {
        this.success = success;
        this.value = value;
        this.error = error;
    }

    public static <T> Result<T> success(T value) {
        return new Result<>(true, value, null);
    }

    public static <T> Result<T> failure(ErrorCode error) {
        Objects.requireNonNull(error, "error");
        return new Result<>(false, null, error);
    }

    public boolean isSuccess() {
        return success;
    }

    public T value() {
        if (!success) {
            throw new IllegalStateException("Result is a failure: " + error);
        }
        return value;
    }

    public ErrorCode error() {
        if (success) {
            throw new IllegalStateException("Result is a success");
        }
        return error;
    }
}
