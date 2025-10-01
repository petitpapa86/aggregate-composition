package com.servicecomposer.engine;

import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.handlers.GetCompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionContext;
import com.servicecomposer.core.registry.CompositionHandlerRegistry;
import com.servicecomposer.core.context.CompositionResult;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@Slf4j
public class CompositionEngine {

    // Context propagation using ThreadLocal for compatibility
    private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> REQUEST_PATH = new ThreadLocal<>();
    private static final ThreadLocal<String> HTTP_METHOD = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_HANDLER = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_PHASE = new ThreadLocal<>();

    // Public getters for context access
    public static String getRequestId() {
        return REQUEST_ID.get();
    }

    public static String getRequestPath() {
        return REQUEST_PATH.get();
    }

    public static String getHttpMethod() {
        return HTTP_METHOD.get();
    }

    public static String getCurrentHandler() {
        return CURRENT_HANDLER.get();
    }

    public static String getCurrentPhase() {
        return CURRENT_PHASE.get();
    }

    private final CompositionHandlerRegistry registry;
    private final ExecutorService backgroundPool = Executors.newCachedThreadPool();

    public CompositionEngine(CompositionHandlerRegistry registry) {
        this.registry = registry;
    }

    public CompositionResult composeGet(HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        String path = request.getRequestURI();
        Map<String, Object> model = new ConcurrentHashMap<>();
        CompositionContext context = new CompositionContext(requestId);

        REQUEST_ID.set(requestId);
        REQUEST_PATH.set(path);
        HTTP_METHOD.set("GET");
        try {
            log.info("Starting GET composition for path: {}", path);
            long startTime = System.currentTimeMillis();

            try {
                List<GetCompositionHandler> handlers = registry.getGetHandlers(path);

                for (GetCompositionHandler handler : handlers) {
                    String handlerName = handler.getClass().getSimpleName();
                    long handlerStart = System.currentTimeMillis();

                    CURRENT_HANDLER.set(handlerName);
                    CURRENT_PHASE.set("GET");
                    try {
                        log.debug("Executing GET handler: {}", handlerName);
                        handler.handleGet(request, model);
                        long duration = System.currentTimeMillis() - handlerStart;
                        context.addExecutionTrace(handlerName, "GET", "handleGet", duration);
                    } catch (Exception e) {
                        long duration = System.currentTimeMillis() - handlerStart;
                        context.addError(handlerName, "GET", e.getMessage(), e);
                        log.error("GET handler {} failed: {}", handlerName, e.getMessage());
                    } finally {
                        CURRENT_HANDLER.remove();
                        CURRENT_PHASE.remove();
                    }
                }

                long totalDuration = System.currentTimeMillis() - startTime;
                context.addExecutionTrace("CompositionEngine", "GET", "total", totalDuration);
                log.info("GET composition completed in {}ms", totalDuration);

            } catch (Exception e) {
                context.addError("CompositionEngine", "GET", "Composition failed: " + e.getMessage(), e);
                log.error("GET composition failed: {}", e.getMessage());
            }

            return new CompositionResult(model, context);
        } finally {
            REQUEST_ID.remove();
            REQUEST_PATH.remove();
            HTTP_METHOD.remove();
        }
    }

    public CompositionResult composePost(HttpServletRequest request, Map<String, Object> body) {
        String requestId = UUID.randomUUID().toString();
        String path = request.getRequestURI();
        Map<String, Object> model = new ConcurrentHashMap<>();
        CompositionContext context = new CompositionContext(requestId);

        // Merge body parameters into the model
        if (body != null) {
            model.putAll(body);
        }

        model.put("__requestId__", requestId);

        REQUEST_ID.set(requestId);
        REQUEST_PATH.set(path);
        HTTP_METHOD.set("POST");
        try {
                    log.info("Starting POST composition for path: {}", path);
                    long startTime = System.currentTimeMillis();

                    try {
                        List<PostCompositionHandler> handlers = registry.getPostHandlers(path);

                        // Phase 1: Initialization
                        executePhase("INITIALIZATION", handlers,
                                (handler) -> handler.onInitialized(request, model, new com.servicecomposer.core.context.CompositionScope()), context);

                        // Phase 2: Update
                        executePhase("UPDATE", handlers,
                                (handler) -> handler.onUpdated(request, model, new com.servicecomposer.core.context.CompositionScope()), context);

                        // Phase 3: Background work (async)
                        startBackgroundWork(handlers, request, model, context);

                        long totalDuration = System.currentTimeMillis() - startTime;
                        context.addExecutionTrace("CompositionEngine", "POST", "total", totalDuration);
                        log.info("POST composition completed in {}ms", totalDuration);

                    } catch (Exception e) {
                        context.addError("CompositionEngine", "POST", "Composition failed: " + e.getMessage(), e);
                        log.error("POST composition failed: {}", e.getMessage());
                    }

                    return new CompositionResult(model, context);
        } finally {
            REQUEST_ID.remove();
            REQUEST_PATH.remove();
            HTTP_METHOD.remove();
        }
    }

    private void executePhase(String phaseName, List<PostCompositionHandler> handlers,
                              HandlerOperation operation, CompositionContext context) {
        log.debug("Starting {} phase", phaseName);
        long phaseStart = System.currentTimeMillis();

        for (PostCompositionHandler handler : handlers) {
            String handlerName = handler.getClass().getSimpleName();
            long handlerStart = System.currentTimeMillis();

            CURRENT_HANDLER.set(handlerName);
            CURRENT_PHASE.set(phaseName);
            try {
                operation.execute(handler);
                long duration = System.currentTimeMillis() - handlerStart;
                context.addExecutionTrace(handlerName, phaseName, "execute", duration);
            } catch (Exception e) {
                long duration = System.currentTimeMillis() - handlerStart;
                context.addError(handlerName, phaseName, e.getMessage(), e);
                log.error("{} phase for {} failed: {}", phaseName, handlerName, e.getMessage());
            } finally {
                CURRENT_HANDLER.remove();
                CURRENT_PHASE.remove();
            }
        }

        long phaseDuration = System.currentTimeMillis() - phaseStart;
        context.addExecutionTrace("CompositionEngine", phaseName, "phase_total", phaseDuration);
    }

    private void startBackgroundWork(List<PostCompositionHandler> handlers, HttpServletRequest request,
                                     Map<String, Object> model, CompositionContext context) {
        log.debug("Starting background work for {} handlers", handlers.size());

        for (PostCompositionHandler handler : handlers) {
            backgroundPool.execute(() -> {
                String handlerName = handler.getClass().getSimpleName();
                long handlerStart = System.currentTimeMillis();

                CURRENT_HANDLER.set(handlerName);
                CURRENT_PHASE.set("BACKGROUND");
                try {
                    handler.onBackgroundWork(request, model, new com.servicecomposer.core.context.CompositionScope());
                    long duration = System.currentTimeMillis() - handlerStart;
                    log.debug("Background work for {} completed in {}ms", handlerName, duration);
                } catch (Exception e) {
                    long duration = System.currentTimeMillis() - handlerStart;
                    log.error("Background work for {} failed: {}", handlerName, e.getMessage());
                } finally {
                    CURRENT_HANDLER.remove();
                    CURRENT_PHASE.remove();
                }
            });
        }
    }

    @FunctionalInterface
    private interface HandlerOperation {
        void execute(PostCompositionHandler handler);
    }
}