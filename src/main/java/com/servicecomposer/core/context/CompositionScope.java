package com.servicecomposer.core.context;


public class CompositionScope {
    public static String getCurrentRequestId() {
        return com.servicecomposer.engine.CompositionEngine.getRequestId();
    }

    public static String getCurrentRequestPath() {
        return com.servicecomposer.engine.CompositionEngine.getRequestPath();
    }

    public static String getCurrentHttpMethod() {
        return com.servicecomposer.engine.CompositionEngine.getHttpMethod();
    }

    public static String getCurrentHandler() {
        return com.servicecomposer.engine.CompositionEngine.getCurrentHandler();
    }

    public static String getCurrentPhase() {
        return com.servicecomposer.engine.CompositionEngine.getCurrentPhase();
    }
}