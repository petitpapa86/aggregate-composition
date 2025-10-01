# Service Composer Framework: Coupling Analysis & Solutions

## Executive Summary

While the Service Composer Framework provides excellent orchestration capabilities, there are **significant coupling issues** that violate bounded context isolation principles. The framework itself doesn't eliminate coupling - it merely moves the coupling from direct service calls to shared composition models and cross-context dependencies.

## Current Coupling Issues

### 🚨 **Critical Coupling: AddToCartReactor**

**Location**: `shared/composition/reactors/AddToCartReactor.java`

**Direct Dependencies** (violates bounded context isolation):
```java
// ❌ DIRECT coupling to 4 bounded contexts
private final ProductService productService;      // Marketing context
private final InventoryService inventoryService;  // Inventory context
private final ShippingService shippingService;    // Shipping context
private final CartService cartService;            // Sales context
```

**Problem**: This reactor has direct compile-time and runtime dependencies on services from all major bounded contexts, completely defeating the purpose of bounded contexts.

### 🚨 **Critical Coupling: InventoryCommitmentReactor**

**Location**: `inventory/infrastructure/reactors/InventoryCommitmentReactor.java`

**Cross-Context Dependencies**:
```java
// ❌ Coupling to Sales context from Inventory context
private final CartService cartService;  // Should not access Sales services
```

**Problem**: Inventory context is directly calling Sales context services, violating domain boundaries.

### ⚠️ **Shared Kernel Coupling**

**Problem**: All bounded contexts share the same kernel types:
- `ProductId` (Sales context) used in Marketing, Inventory, Shipping
- `CartId` (Sales context) used in Shipping, Inventory
- `Money` (Shared kernel) - acceptable for shared concepts

**Impact**: Changes to Sales context can break other contexts.

## Root Cause Analysis

### 1. **Framework Misuse**
The Service Composer Framework doesn't prevent coupling - it enables it by providing:
- Shared composition models accessible to all reactors
- Direct service injection capabilities
- No enforcement of bounded context boundaries

### 2. **Reactor Pattern Flaws**
- Reactors are placed in "shared" space but have domain-specific logic
- Cross-cutting concerns are implemented as direct service calls
- No clear ownership or responsibility boundaries

### 3. **Composition Model as Global State**
- `TypedCompositionModel` acts as a global shared state
- Any reactor can read/write any data
- No schema validation or ownership enforcement

## Coupling Impact Assessment

### Technical Debt
- **Maintainability**: Changes in one context break others
- **Testability**: Cross-context dependencies make unit testing difficult
- **Scalability**: Tight coupling prevents independent scaling
- **Evolution**: Bounded contexts cannot evolve independently

### Business Impact
- **Time-to-Market**: Coupled changes require coordinated releases
- **Risk**: Changes in one domain can break others
- **Complexity**: Understanding system behavior requires knowledge of all contexts

## Solutions & Architecture Improvements

### Solution 1: **Event-Driven Architecture with Domain Events**

**Current Problem**: Direct service calls between contexts
**Solution**: Replace direct calls with domain events

```java
// ✅ Event-driven approach
@Service
public class AddToCartOrchestrator {

    private final ApplicationEventPublisher eventPublisher;

    public void orchestrateAddToCart(AddToCartCommand command) {
        // Step 1: Validate product (local to marketing)
        var productValidated = validateProduct(command.getProductId());
        if (!productValidated) {
            throw new ProductNotAvailableException();
        }

        // Step 2: Publish domain event instead of direct call
        eventPublisher.publishEvent(new ProductValidationSucceededEvent(
            command.getProductId(),
            command.getCartId(),
            command.getQuantity()
        ));
    }
}

// ✅ Event listeners in respective contexts
@Component
public class InventoryReservationHandler {

    @EventListener
    public void handleProductValidationSucceeded(ProductValidationSucceededEvent event) {
        // Handle inventory reservation in Inventory context
        reserveInventory(event.getProductId(), event.getQuantity());
    }
}
```

**Benefits**:
- Loose coupling between contexts
- Independent evolution of each context
- Better testability and maintainability

### Solution 2: **Anti-Corruption Layer Pattern**

**Current Problem**: Shared kernel types cause coupling
**Solution**: Implement anti-corruption layers

```java
// ✅ Anti-corruption layer for Inventory context
@Component
public class SalesToInventoryAdapter {

    private final CartQueryService cartQueryService; // Local interface

    // Translates Sales domain objects to Inventory domain objects
    public InventoryReservationRequest adapt(Cart cart) {
        return new InventoryReservationRequest(
            cart.getItems().stream()
                .map(item -> new ReservationItem(
                    adaptProductId(item.getProductId()), // Convert ID types
                    item.getQuantity()
                ))
                .collect(Collectors.toList())
        );
    }

    private InventoryProductId adaptProductId(SalesProductId salesId) {
        // Translation logic
        return InventoryProductId.of(salesId.getValue());
    }
}
```

### Solution 3: **Saga Pattern with Local Transactions**

**Current Problem**: Distributed orchestration with tight coupling
**Solution**: Implement sagas with local transaction boundaries

```java
// ✅ Saga orchestrator (no direct service calls)
@Component
public class PurchaseSagaOrchestrator {

    private final SagaRepository sagaRepository;
    private final EventPublisher eventPublisher;

    public void startPurchase(PurchaseCommand command) {
        var saga = PurchaseSaga.create(command);
        sagaRepository.save(saga);

        // Start with first step
        eventPublisher.publishEvent(new PurchaseStartedEvent(saga.getId()));
    }

    @EventListener
    public void handleOrderValidated(OrderValidatedEvent event) {
        var saga = sagaRepository.findById(event.getSagaId());
        saga.markOrderValidated();
        sagaRepository.save(saga);

        // Trigger next step
        eventPublisher.publishEvent(new InventoryReservationRequestedEvent(saga.getId()));
    }
}
```

### Solution 4: **Context-Specific Composition Models**

**Current Problem**: Global shared state
**Solution**: Context-specific models with validation

```java
// ✅ Context-specific composition models
public interface CompositionModel {
    <T> Optional<T> get(String key, Class<T> type);
    void put(String key, Object value);
}

public class SalesCompositionModel implements CompositionModel {
    // Only sales-related data
    private final Map<String, Object> data = new HashMap<>();

    public Optional<Cart> getCart() {
        return get("cart", Cart.class);
    }

    public void setCart(Cart cart) {
        put("cart", cart);
    }
}

public class InventoryCompositionModel implements CompositionModel {
    // Only inventory-related data
    private final Map<String, Object> getData = new HashMap<>();

    public Optional<StockItem> getStockItem() {
        return get("stockItem", StockItem.class);
    }
}
```

### Solution 5: **Command-Query Responsibility Segregation (CQRS)**

**Current Problem**: Mixed read/write operations
**Solution**: Separate command and query models

```java
// ✅ CQRS with separate models
public class AddToCartCommand {
    private final CartId cartId;
    private final ProductId productId;
    private final int quantity;

    // Command validation logic
}

public class CartView {
    private final CartId id;
    private final List<CartItemView> items;
    private final Money total;

    // Read-only view
}

// Command Handler (write model)
@Component
public class AddToCartCommandHandler {

    public void handle(AddToCartCommand command) {
        // Validate and execute command
        // Publish events
    }
}

// Query Handler (read model)
@Component
public class CartQueryHandler {

    public Optional<CartView> getCart(CartId cartId) {
        // Return read-only view
    }
}
```

## Implementation Roadmap

### Phase 1: **Foundation** (Immediate - 2 weeks)
1. **Introduce Domain Events**
   - Define core domain events
   - Implement event publishing infrastructure
   - Create event listeners for existing logic

2. **Anti-Corruption Layers**
   - Identify shared kernel violations
   - Create adapters for cross-context communication
   - Implement ID translation logic

### Phase 2: **Refactor Reactors** (3-4 weeks)
1. **Replace Direct Service Calls**
   - Convert AddToCartReactor to event-driven
   - Refactor InventoryCommitmentReactor
   - Implement saga pattern for purchases

2. **Context-Specific Models**
   - Create bounded context-specific composition models
   - Add validation and schema enforcement
   - Migrate existing reactors

### Phase 3: **Advanced Patterns** (4-6 weeks)
1. **CQRS Implementation**
   - Separate read/write models
   - Implement command handlers
   - Create query handlers

2. **Saga Orchestration**
   - Implement saga pattern for complex workflows
   - Add compensation logic
   - Create saga monitoring

## Migration Strategy

### Incremental Migration
1. **Start with New Features**: Use new patterns for new functionality
2. **Gradual Refactoring**: Migrate existing reactors incrementally
3. **Feature Flags**: Use feature flags to switch between old/new implementations
4. **Parallel Running**: Run both implementations during transition

### Testing Strategy
1. **Contract Testing**: Ensure bounded context contracts remain stable
2. **Integration Testing**: Test cross-context communication
3. **End-to-End Testing**: Validate complete workflows
4. **Performance Testing**: Ensure new architecture meets performance requirements

## Success Metrics

### Coupling Reduction Metrics
- **Direct Dependencies**: Reduce cross-context service dependencies by 80%
- **Shared State**: Eliminate global composition model usage
- **Event Usage**: 90% of cross-context communication through events

### Quality Metrics
- **Test Coverage**: Maintain 85%+ test coverage during refactoring
- **Build Stability**: Zero regression in existing functionality
- **Performance**: No degradation in response times

### Business Metrics
- **Deployment Frequency**: Increase from monthly to weekly deployments
- **Change Failure Rate**: Reduce from 15% to <5%
- **Time-to-Market**: Reduce cross-team coordination time by 60%

## Conclusion

The Service Composer Framework provides excellent orchestration capabilities, but **it doesn't automatically solve coupling issues**. The current implementation has significant coupling problems that violate bounded context principles.

**Key Takeaways**:
1. **Framework ≠ Architecture**: The framework enables patterns but doesn't enforce good architecture
2. **Event-Driven is Essential**: Domain events are crucial for maintaining bounded context isolation
3. **Incremental Migration**: Large refactoring requires careful planning and incremental changes
4. **Testing is Critical**: Comprehensive testing ensures architectural changes don't break functionality

**Immediate Actions**:
1. Stop adding new cross-context service dependencies
2. Start implementing domain events for new features
3. Create anti-corruption layers for existing violations
4. Plan incremental migration of existing reactors

The goal is to achieve **true bounded context isolation** while maintaining the orchestration benefits of the Service Composer Framework.</content>
<parameter name="filePath">c:\Users\alseny\Desktop\react projects\all-our-aggregate\Service-Composer-Coupling-Analysis.md