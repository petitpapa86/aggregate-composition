package com.servicecomposer.shared.kernel;

import java.util.Objects;

/**
 * Base class for all entity IDs in the system.
 * Provides type safety and ensures IDs are immutable.
 */
public abstract class EntityId<T> {
    protected final T value;

    protected EntityId(T value) {
        this.value = Objects.requireNonNull(value, "ID value cannot be null");
    }

    public T getValue() {
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        EntityId<?> entityId = (EntityId<?>) obj;
        return Objects.equals(value, entityId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + value + ")";
    }
}