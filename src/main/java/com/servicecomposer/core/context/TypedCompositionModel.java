package com.servicecomposer.core.context;

import java.util.Map;
import java.util.Optional;

/**
 * Type-safe wrapper around the composition model map.
 * Provides convenient methods to access and store typed data without casting.
 */
public class TypedCompositionModel {
    private final Map<String, Object> model;

    public TypedCompositionModel(Map<String, Object> model) {
        this.model = model;
    }

    // Generic getter with type safety
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(String key, Class<T> type) {
        Object value = model.get(key);
        if (value == null) {
            return Optional.empty();
        }
        if (type.isInstance(value)) {
            return Optional.of((T) value);
        }
        throw new ClassCastException("Value for key '" + key + "' is not of type " + type.getSimpleName());
    }

    // Generic getter that throws if not found
    public <T> T getRequired(String key, Class<T> type) {
        return get(key, type).orElseThrow(() ->
            new IllegalStateException("Required key '" + key + "' not found or wrong type"));
    }

    // Generic setter
    public <T> void put(String key, T value) {
        model.put(key, value);
    }

    // Convenience methods for common types
    public Optional<String> getString(String key) {
        return get(key, String.class);
    }

    public String getRequiredString(String key) {
        return getRequired(key, String.class);
    }

    public Optional<Integer> getInteger(String key) {
        return get(key, Integer.class);
    }

    public Optional<Double> getDouble(String key) {
        return get(key, Double.class);
    }

    public Optional<Boolean> getBoolean(String key) {
        return get(key, Boolean.class);
    }

    // Access to underlying map for compatibility
    public Map<String, Object> getModel() {
        return model;
    }

    // Delegate other map operations
    public boolean containsKey(String key) {
        return model.containsKey(key);
    }

    public void remove(String key) {
        model.remove(key);
    }
}