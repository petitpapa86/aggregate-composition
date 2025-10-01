package com.servicecomposer.shared.kernel;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Result type for functional programming patterns.
 * Represents either a successful value or a failure with an error message.
 * Used in closure-based business functions for better error handling and testability.
 */
public class Result<T, E> {
    private final T value;
    private final E error;
    private final boolean success;

    private Result(T value, E error, boolean success) {
        this.value = value;
        this.error = error;
        this.success = success;
    }

    public static <T, E> Result<T, E> success(T value) {
        return new Result<>(value, null, true);
    }

    public static <T, E> Result<T, E> failure(E error) {
        return new Result<>(null, error, false);
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isFailure() {
        return !success;
    }

    public T getValue() {
        if (!success) {
            throw new IllegalStateException("Cannot get value from failed result");
        }
        return value;
    }

    public E getError() {
        if (success) {
            throw new IllegalStateException("Cannot get error from successful result");
        }
        return error;
    }

    public T getValueOrDefault(T defaultValue) {
        return success ? value : defaultValue;
    }

    public Result<T, E> mapValue(Function<T, T> mapper) {
        if (success) {
            return Result.success(mapper.apply(value));
        }
        return this;
    }

    public <U> Result<U, E> map(Function<T, U> mapper) {
        if (success) {
            return Result.success(mapper.apply(value));
        }
        return Result.failure(error);
    }

    public Result<T, E> flatMap(Function<T, Result<T, E>> mapper) {
        if (success) {
            return mapper.apply(value);
        }
        return this;
    }

    public Result<T, E> onSuccess(Consumer<T> consumer) {
        if (success) {
            consumer.accept(value);
        }
        return this;
    }

    public Result<T, E> onFailure(Consumer<E> consumer) {
        if (!success) {
            consumer.accept(error);
        }
        return this;
    }

    @Override
    public String toString() {
        if (success) {
            return "Result.success(" + value + ")";
        } else {
            return "Result.failure(" + error + ")";
        }
    }
}