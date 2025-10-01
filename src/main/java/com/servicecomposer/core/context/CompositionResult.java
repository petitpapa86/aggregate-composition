package com.servicecomposer.core.context;

import java.util.Map;

public record CompositionResult(Map<String, Object> model, CompositionContext context) {
    public boolean hasErrors() {
        return context.hasErrors();
    }
}