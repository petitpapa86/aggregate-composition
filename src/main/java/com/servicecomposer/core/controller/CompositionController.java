package com.servicecomposer.core.controller;


import com.servicecomposer.core.context.CompositionResult;
import com.servicecomposer.engine.CompositionEngine;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

@RestController
public class CompositionController {
    private static final Logger logger = LoggerFactory.getLogger(CompositionController.class);
    private final CompositionEngine engine;

    public CompositionController(CompositionEngine engine) {
        this.engine = engine;
    }

    @GetMapping("/**")
    public ResponseEntity<?> handleGet(HttpServletRequest request) {
        CompositionResult result = engine.composeGet(request);

        if (result.model().isEmpty() && !result.context().hasErrors()) {
            return ResponseEntity.notFound().build();
        }

        return buildResponse(result);
    }

    @PostMapping("/**")
    public ResponseEntity<?> handlePost(@RequestBody Map<String, Object> body,
                                        HttpServletRequest request) {
        CompositionResult result = engine.composePost(request, body);
        return buildResponse(result);
    }

    @PutMapping("/**")
    public ResponseEntity<?> handlePut(@RequestBody Map<String, Object> body,
                                       HttpServletRequest request) {
        // Reuse POST logic
        CompositionResult result = engine.composePost(request, body);
        return buildResponse(result);
    }

    private ResponseEntity<?> buildResponse(CompositionResult result) {
        Map<String, Object> response = result.model();

        if (result.context().hasErrors()) {
            response.put("errors", result.context().getErrors());
            response.put("success", false);
            return ResponseEntity.badRequest().body(response);
        }

        response.put("success", true);
        response.put("requestId", result.context().getRequestId());
        return ResponseEntity.ok(response);
    }
}