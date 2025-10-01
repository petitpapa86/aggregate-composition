package com.servicecomposer.core.registry;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.GetCompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class CompositionHandlerRegistry implements ApplicationContextAware {
    private final Map<String, List<HandlerInfo>> getHandlers = new HashMap<>();
    private final Map<String, List<HandlerInfo>> postHandlers = new HashMap<>();

    @Override
    public void setApplicationContext(ApplicationContext ctx) {
        Map<String, Object> annotatedBeans = ctx.getBeansWithAnnotation(CompositionHandler.class);

        for (Object bean : annotatedBeans.values()) {
            CompositionHandler annotation = bean.getClass().getAnnotation(CompositionHandler.class);
            String route = annotation.route();
            int order = annotation.order();

            if (bean instanceof GetCompositionHandler) {
                getHandlers.computeIfAbsent(route, k -> new ArrayList<>())
                        .add(new HandlerInfo(bean, order));
            }

            if (bean instanceof PostCompositionHandler) {
                postHandlers.computeIfAbsent(route, k -> new ArrayList<>())
                        .add(new HandlerInfo(bean, order));
            }
        }

        // Sort handlers by order
        getHandlers.values().forEach(list -> list.sort(Comparator.comparingInt(HandlerInfo::order)));
        postHandlers.values().forEach(list -> list.sort(Comparator.comparingInt(HandlerInfo::order)));
    }

    public List<GetCompositionHandler> getGetHandlers(String path) {
        return findMatchingHandlers(getHandlers, path);
    }

    public List<PostCompositionHandler> getPostHandlers(String path) {
        return findMatchingHandlers(postHandlers, path);
    }

    private <T> List<T> findMatchingHandlers(Map<String, List<HandlerInfo>> handlerMap, String path) {
        return handlerMap.entrySet().stream()
                .filter(entry -> matchesRoute(entry.getKey(), path))
                .flatMap(entry -> entry.getValue().stream())
                .map(info -> (T) info.handler())
                .toList();
    }

    private boolean matchesRoute(String routePattern, String path) {
        // Convert route pattern to regex
        // Replace {variable} with ([^/]+) to match any characters except /
        String regex = routePattern.replaceAll("\\{[^}]+\\}", "([^/]+)");
        return path.matches(regex);
    }

    private record HandlerInfo(Object handler, int order) {}
}
