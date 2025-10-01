# Domain-Driven Design Refactoring: Bounded Context Identity Isolation

## Overview

This document describes the architectural refactoring that addresses the critical DDD violation where all bounded contexts shared the same `ProductId` type, creating tight coupling across the entire system. The solution implements true bounded context isolation using context-specific identities, anti-corruption layers, and event-driven communication.

## The Problem

### Original Architecture Issues

The Service Composer Framework, while providing orchestration capabilities, was actually **enabling coupling** rather than preventing it:

1. **Shared Identity Types**: All bounded contexts (Sales, Marketing, Inventory, Shipping) used the same `ProductId` class
2. **Forced Schema Coupling**: Each context was forced to use identical database schemas with the same ID format
3. **Direct Service Calls**: The `AddToCartReactor` made direct method calls to services across bounded contexts
4. **Tight Coupling**: Changes in one context could break functionality in others

### DDD Violation

This violated the fundamental DDD principle that **bounded contexts should be isolated** and communicate through well-defined interfaces, not shared types.

## The Solution: Context-Specific Identity Architecture

### Core Components

#### 1. Context-Specific Identity Types

Each bounded context now has its own identity type with validation:

```java
// Sales Context
public class SalesProductId extends EntityId {
    // Format: "SALES-{numeric_id}"
    // Example: "SALES-123"
}

// Marketing Context
public class MarketingProductId extends EntityId {
    // Format: "MKT-{numeric_id}"
    // Example: "MKT-123"
}

// Inventory Context
public class InventoryProductId extends EntityId {
    // Format: "INV-{numeric_id}"
    // Example: "INV-123"
}

// Shipping Context
public class ShippingProductId extends EntityId {
    // Format: "SHIP-{numeric_id}"
    // Example: "SHIP-123"
}
```

#### 2. Identity Correlation System

A dedicated system maintains relationships between context-specific identities:

```java
@Entity
public class ProductIdentityCorrelation {
    @Id
    private String correlationId; // e.g., "CORR-001"

    private String salesProductId;      // "SALES-123"
    private String marketingProductId;  // "MKT-123"
    private String inventoryProductId;  // "INV-123"
    private String shippingProductId;   // "SHIP-123"

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### 3. Anti-Corruption Layer Adapters

Adapters provide safe translation between bounded contexts:

```java
@Component
public class SalesToMarketingAdapter {
    private final ProductIdentityCorrelationRepository correlationRepository;

    public MarketingProductId translateToMarketing(SalesProductId salesId) {
        // Lookup correlation and return MarketingProductId
    }
}
```

#### 4. Domain Events

Event-driven communication replaces direct service calls:

```java
// Events flow through the system
ProductValidationRequestedEvent → ProductValidatedEvent → InventoryAvailableEvent → ShippingCalculatedEvent → AddToCartCompletedEvent
```

## How It Works: The Complete Workflow

### Sequence Diagram

```mermaid
sequenceDiagram
    participant User
    participant AddToCartReactor
    participant SalesToMarketingAdapter
    participant SalesToInventoryAdapter
    participant SalesToShippingAdapter
    participant DomainEventPublisher
    participant MarketingHandler
    participant InventoryHandler
    participant ShippingHandler
    participant SalesCompletionHandler

    User->>AddToCartReactor: POST /cart/{cartId}/add (productId: "SALES-123")

    rect rgb(240, 248, 255)
        Note over AddToCartReactor: Anti-Corruption Layer Translation
        AddToCartReactor->>SalesToMarketingAdapter: translateToMarketing("SALES-123")
        SalesToMarketingAdapter-->>AddToCartReactor: "MKT-123"

        AddToCartReactor->>SalesToInventoryAdapter: translateToInventory("SALES-123")
        SalesToInventoryAdapter-->>AddToCartReactor: "INV-123"

        AddToCartReactor->>SalesToShippingAdapter: translateToShipping("SALES-123")
        SalesToShippingAdapter-->>AddToCartReactor: "SHIP-123"
    end

    AddToCartReactor->>DomainEventPublisher: publish(ProductValidationRequestedEvent)

    rect rgb(255, 248, 220)
        Note over MarketingHandler: Marketing Context - Validation
        DomainEventPublisher-->>MarketingHandler: ProductValidationRequestedEvent
        MarketingHandler->>MarketingProductService: validateProduct("MKT-123")
        MarketingProductService-->>MarketingHandler: validation result
        MarketingHandler->>DomainEventPublisher: publish(ProductValidatedEvent)
    end

    rect rgb(255, 240, 245)
        Note over InventoryHandler: Inventory Context - Availability Check
        DomainEventPublisher-->>InventoryHandler: ProductValidatedEvent
        InventoryHandler->>InventoryService: getAvailableQuantity("INV-123")
        InventoryService-->>InventoryHandler: available quantity
        InventoryHandler->>DomainEventPublisher: publish(InventoryAvailableEvent)
    end

    rect rgb(240, 255, 240)
        Note over ShippingHandler: Shipping Context - Cost Calculation
        DomainEventPublisher-->>ShippingHandler: InventoryAvailableEvent
        ShippingHandler->>ShippingService: calculateShippingCost("SHIP-123", quantity)
        ShippingService-->>ShippingHandler: shipping cost & delivery time
        ShippingHandler->>DomainEventPublisher: publish(ShippingCalculatedEvent)
    end

    rect rgb(255, 250, 240)
        Note over SalesCompletionHandler: Sales Context - Cart Completion
        DomainEventPublisher-->>SalesCompletionHandler: ShippingCalculatedEvent
        SalesCompletionHandler->>SalesProductService: addToCart("SALES-123", quantity)
        SalesProductService-->>SalesCompletionHandler: cart updated
        SalesCompletionHandler->>DomainEventPublisher: publish(AddToCartCompletedEvent)
    end

    DomainEventPublisher-->>AddToCartReactor: AddToCartCompletedEvent
    AddToCartReactor-->>User: Success response with cart summary
```

### Detailed Workflow Steps

1. **User Request**: User submits add-to-cart request with Sales product ID ("SALES-123")

2. **Identity Translation**: AddToCartReactor uses Anti-Corruption Layer adapters to translate the Sales product ID to context-specific IDs for all bounded contexts

3. **Validation Request**: Reactor publishes `ProductValidationRequestedEvent` containing all correlated product IDs

4. **Marketing Validation**: Marketing context validates the product exists and is available for purchase

5. **Inventory Check**: Inventory context checks stock availability for the product

6. **Shipping Calculation**: Shipping context calculates delivery costs and estimates

7. **Cart Completion**: Sales context adds the item to the cart with all calculated information

8. **Response**: User receives success confirmation with complete cart summary

### Asynchronous Processing

The workflow uses asynchronous event processing with correlation IDs to track requests across bounded contexts. We use a lightweight `OperationContext` with `CountDownLatch` and `AtomicReference` for efficient coordination:

```java
private static class OperationContext {
    final CountDownLatch latch = new CountDownLatch(1);
    final AtomicReference<AddToCartCompletedEvent> result = new AtomicReference<>();

    void complete(AddToCartCompletedEvent event) {
        result.set(event);
        latch.countDown();
    }

    AddToCartCompletedEvent waitForCompletion(long timeoutSeconds) throws InterruptedException {
        if (latch.await(timeoutSeconds, TimeUnit.SECONDS)) {
            return result.get();
        }
        throw new InterruptedException("Timeout waiting for completion");
    }
}
```

**Spring Boot Virtual Thread Configuration:**
```yaml
spring:
  threads:
    virtual:
      enabled: true  # Enable virtual threads for better concurrency
```

#### CountDownLatch vs Virtual Threads: Key Differences

| Aspect | CountDownLatch | Virtual Threads |
|--------|----------------|----------------|
| **Purpose** | Thread coordination/synchronization | Execution model for concurrency |
| **What it does** | Allows threads to wait for operations to complete | Enables lightweight thread management by JVM |
| **Performance Impact** | Minimal coordination overhead | Massive scalability improvement for I/O operations |
| **Use Case** | Waiting for async event completion | Handling many concurrent requests efficiently |
| **Configuration** | Code-level synchronization | Spring Boot property: `spring.threads.virtual.enabled=true` |

**Why Both?** CountDownLatch provides the coordination mechanism we need for our event-driven workflow, while virtual threads give us the scalability to handle many concurrent add-to-cart operations without exhausting platform threads.

## Why This Architecture is Better

### 1. **True Bounded Context Isolation**

**Before**: All contexts shared `ProductId`, forcing identical schemas
**After**: Each context has its own identity type and schema freedom

```java
// Before: Forced coupling
public class ProductService {
    public void validate(ProductId id) // Same ID type everywhere
}

// After: Context isolation
public class MarketingProductService {
    public void validate(MarketingProductId id) // Marketing-specific
}
```

### 2. **Loose Coupling Through Events**

**Before**: Direct service calls creating tight dependencies
**After**: Event-driven communication with no direct coupling

```java
// Before: Tight coupling
marketingService.validate(productId);
inventoryService.checkStock(productId);

// After: Loose coupling through events
domainEventPublisher.publish(new ProductValidationRequestedEvent(...));
```

### 3. **Anti-Corruption Layer Protection**

**Before**: Contexts directly exposed to each other's data models
**After**: Adapters provide safe translation between contexts

```java
// Safe translation between contexts
MarketingProductId marketingId = salesToMarketingAdapter.translateToMarketing(salesId);
```

### 4. **Independent Evolution**

**Before**: Changes in one context could break others
**After**: Contexts can evolve independently with adapter updates

### 5. **Testability and Maintainability**

**Before**: Complex integration tests required
**After**: Each context can be tested in isolation

### 6. **Scalability Benefits**

**Before**: Monolithic processing bottleneck
**After**: Asynchronous event processing allows horizontal scaling

## Database Schema Evolution

### Before: Forced Uniformity
```sql
-- All contexts forced to use same schema
CREATE TABLE products (
    id BIGINT PRIMARY KEY,  -- Same ID everywhere
    name VARCHAR(255),
    -- Marketing fields
    -- Inventory fields
    -- Shipping fields
    -- All mixed together
);
```

### After: Context-Specific Schemas
```sql
-- Marketing context
CREATE TABLE marketing_products (
    marketing_product_id VARCHAR(50) PRIMARY KEY, -- "MKT-123"
    product_name VARCHAR(255),
    is_active BOOLEAN,
    marketing_description TEXT
);

-- Inventory context
CREATE TABLE inventory_stock (
    inventory_product_id VARCHAR(50) PRIMARY KEY, -- "INV-123"
    available_quantity INT,
    reserved_quantity INT,
    location VARCHAR(100)
);

-- Correlation table
CREATE TABLE product_identity_correlation (
    correlation_id VARCHAR(50) PRIMARY KEY,
    sales_product_id VARCHAR(50),
    marketing_product_id VARCHAR(50),
    inventory_product_id VARCHAR(50),
    shipping_product_id VARCHAR(50)
);
```

## Migration Strategy

1. **Phase 1**: Deploy new identity types alongside existing system
2. **Phase 2**: Populate correlation table with existing product mappings
3. **Phase 3**: Gradually migrate services to use context-specific identities
4. **Phase 4**: Update Service Composer Framework to use event-driven orchestration
5. **Phase 5**: Remove old shared identity types

## Benefits Summary

| Aspect | Before | After |
|--------|--------|-------|
| **Coupling** | Tight coupling across contexts | Loose coupling through events |
| **Schema Freedom** | Forced identical schemas | Independent schema evolution |
| **Testing** | Complex integration tests | Isolated unit tests |
| **Scalability** | Synchronous bottlenecks | Asynchronous processing |
| **Maintenance** | Changes break other contexts | Independent evolution |
| **DDD Compliance** | Violation of bounded contexts | Proper DDD implementation |

This refactoring transforms the Service Composer Framework from a coupling enabler to a true DDD orchestration framework that respects bounded context boundaries while enabling cross-context workflows through proper architectural patterns.</content>
<parameter name="filePath">c:\Users\alseny\Desktop\react projects\all-our-aggregate\DDD_REFACTORING_DOCUMENTATION.md