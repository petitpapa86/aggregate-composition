package com.servicecomposer.core.context;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CompositionContext {
    private final String requestId;
    private final Map<String, Object> sharedData = new ConcurrentHashMap<>();
    private final List<ErrorDetail> errors = new ArrayList<>();
    private final List<ExecutionTrace> executionTrace = new ArrayList<>();

    public CompositionContext(String requestId) {
        this.requestId = requestId;
    }

    public String getRequestId() {
        return requestId;
    }

    public Map<String, Object> getSharedData() {
        return sharedData;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public List<ErrorDetail> getErrors() {
        return errors;
    }

    public List<ExecutionTrace> getExecutionTrace() {
        return executionTrace;
    }

    public void addError(String handlerName, String phase, String message, Exception exception) {
        ErrorDetail error = new ErrorDetail(handlerName, phase, message,
                exception.getClass().getSimpleName(), exception.getMessage(), Instant.now());
        errors.add(error);
    }

    public void addExecutionTrace(String handlerName, String phase, String operation, long durationMs) {
        ExecutionTrace trace = new ExecutionTrace(handlerName, phase, operation, durationMs, Instant.now());
        executionTrace.add(trace);
    }

    public record ErrorDetail(String handlerName, String phase, String message,
                              String exceptionType, String stackTrace, Instant timestamp) {}

    public record ExecutionTrace(String handlerName, String phase, String operation,
                                 long durationMs, Instant timestamp) {}
}
