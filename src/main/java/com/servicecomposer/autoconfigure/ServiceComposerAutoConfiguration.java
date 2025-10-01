package com.servicecomposer.autoconfigure;


import com.servicecomposer.core.controller.CompositionController;
import com.servicecomposer.core.registry.CompositionHandlerRegistry;
import com.servicecomposer.engine.CompositionEngine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ServiceComposerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CompositionHandlerRegistry compositionHandlerRegistry() {
        return new CompositionHandlerRegistry();
    }

    @Bean
    @ConditionalOnMissingBean
    public CompositionEngine compositionEngine(CompositionHandlerRegistry registry) {
        return new CompositionEngine(registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public CompositionController compositionController(CompositionEngine engine) {
        return new CompositionController(engine);
    }
}