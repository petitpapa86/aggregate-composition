package com.servicecomposer.shared.infrastructure.adapters;

/**
 * Exception thrown when a product identity correlation cannot be found
 */
public class ProductCorrelationNotFoundException extends RuntimeException {

    public ProductCorrelationNotFoundException(String message) {
        super(message);
    }

    public ProductCorrelationNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}