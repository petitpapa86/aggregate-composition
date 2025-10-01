package com.servicecomposer.core.handlers;

import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
public interface GetCompositionHandler {
    void handleGet(HttpServletRequest request, Map<String, Object> composedModel);
}
