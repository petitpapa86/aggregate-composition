package com.servicecomposer.shared.domain.events;

/**
 * Domain Event Publisher interface for publishing domain events
 */
public interface DomainEventPublisher {

    /**
     * Publishes a domain event
     */
    void publish(Object event);
}