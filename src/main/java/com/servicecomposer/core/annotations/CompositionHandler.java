package com.servicecomposer.core.annotations;

import org.springframework.stereotype.Component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface CompositionHandler {
    String route();
    int order() default 0;
    HttpMethod[] methods() default {HttpMethod.GET, HttpMethod.POST};

    enum HttpMethod {
        GET, POST, PUT, DELETE
    }
}