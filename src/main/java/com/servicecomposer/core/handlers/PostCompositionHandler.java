package com.servicecomposer.core.handlers;

import com.servicecomposer.core.context.CompositionScope;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;

public interface PostCompositionHandler {
    default void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {}
    default void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {}
    default void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {}
}
