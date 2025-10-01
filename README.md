# Service Composer Framework - Complete Development Guide

## Framework Overview

The Service Composer Framework is a Spring Boot-based framework for building composable applications using Domain-Driven Design principles with **Closure-Based Architecture**. It enables request-time composition across bounded contexts without tight coupling, featuring functional programming patterns for enhanced testability and maintainability.

## Core Concepts

### 1. Bounded Contexts
Isolated domain modules with their own models and logic
- No dependencies on other bounded contexts
- No presentation layer inside bounded contexts
- Each context owns its data and business rules

### 2. Closure-Based Architecture
**Repository Function Factories**: Database operations encapsulated in factory methods returning `Function<>` closures
**Pure Business Functions**: Business logic as static methods taking dependencies as function parameters
**Functional Dependency Injection**: Services inject function dependencies instead of concrete classes
**Result<T, E> Type**: Functional error handling with success/failure patterns

### 3. Composition Handlers
Subscribe to HTTP routes and execute in defined order, sharing data through a common model:
- **Composers**: GET handlers that initiate data gathering
- **Orchestrators**: POST handlers that coordinate complex workflows
- **Reactors**: Cross-context handlers that react to shared model changes

### 4. Execution Flow
```
HTTP Request → Composition Engine → Handlers (in order) → Shared Model → Response
```

## Step-by-Step Implementation Guide

### Step 1: Define Bounded Contexts
Each bounded context should represent a cohesive business domain with its own data ownership.

### Step 2: Create Domain Models
```java
// bounded_contexts/sales/domain/models/Cart.java
package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.EntityId;
import lombok.Value;

@Value
public class Cart {
    CartId id;
    List<CartItem> items;
    Money totalPrice;

    // Pure domain logic
    public Cart addItem(CartItem item) {
        // Business logic only
    }
}
```

### Step 3: Implement Repository Function Factories
```java
// bounded_contexts/sales/infrastructure/repositories/SalesRepositoryFunctions.java
@Component
public class SalesRepositoryFunctions {
    private final JpaCartRepository repository;

    public Function<CartId, Result<Optional<Cart>, String>> findCartByIdFunc() {
        return cartId -> {
            try {
                Optional<Cart> cart = repository.findById(cartId);
                return Result.success(cart);
            } catch (Exception e) {
                return Result.failure("Failed to find cart: " + e.getMessage());
            }
        };
    }
}
```

### Step 4: Create Pure Business Functions
```java
// bounded_contexts/sales/domain/services/CartBusinessFunctions.java
public class CartBusinessFunctions {
    public static Result<Cart, String> addItemToCart(
            AddToCartCommand command,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc,
            Function<ProductId, Result<Optional<ProductPrice>, String>> findPriceFunc,
            Function<Cart, Result<Cart, String>> saveCartFunc) {

        return findCartFunc.apply(command.cartId)
            .flatMap(cartOpt -> cartOpt.map(Result::success)
                .orElseGet(() -> Result.success(new Cart(command.cartId, List.of(), Money.zero()))))
            .flatMap(cart -> findPriceFunc.apply(command.productId)
                .map(price -> cart.addItem(new CartItem(command.productId, command.quantity, price))))
            .flatMap(saveCartFunc);
    }
}
```

### Step 5: Implement Domain Services with Closure-Based DI
```java
// bounded_contexts/sales/domain/services/CartService.java
@Service
public class CartService {
    private final Function<CartId, Result<Optional<Cart>, String>> findCartFunc;
    private final Function<ProductId, Result<Optional<ProductPrice>, String>> findPriceFunc;
    private final Function<Cart, Result<Cart, String>> saveCartFunc;

    public CartService(SalesRepositoryFunctions repoFuncs, ProductPriceRepositoryFunctions priceFuncs) {
        this.findCartFunc = repoFuncs.findCartByIdFunc();
        this.findPriceFunc = priceFuncs.findActivePriceFunc();
        this.saveCartFunc = repoFuncs.saveCartFunc();
    }

    public Result<Cart, String> addItem(AddToCartCommand command) {
        return CartBusinessFunctions.addItemToCart(command, findCartFunc, findPriceFunc, saveCartFunc);
    }
}
```
GET Handler Example
java
// shared/composition/reactors/UserCompositionHandler.java
package com.yourapp.shared.composition.reactors;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.GetCompositionHandler;
import com.yourapp.bounded_contexts.identity.domain.services.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@CompositionHandler(route = "/users", order = 1)
public class UserCompositionHandler implements GetCompositionHandler {

    private final UserService userService;
    
    @Override
    public void handleGet(HttpServletRequest request, Map<String, Object> composedModel) {
        String userId = extractUserId(request);
        userService.findById(new UserId(userId)).ifPresent(user -> {
            composedModel.put("user", Map.of(
                "id", user.getId().getValue(),
                "name", user.getName(),
                "email", user.getEmail()
            ));
        });
    }
    
    private String extractUserId(HttpServletRequest request) {
        // Extract from path or parameters
    }
}
POST Handler Example
java
// shared/composition/orchestrators/PurchaseOrchestrator.java
package com.yourapp.shared.composition.orchestrators;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@CompositionHandler(route = "/purchases", methods = CompositionHandler.HttpMethod.POST)
public class PurchaseOrchestrator implements PostCompositionHandler {

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        log.info("[{}] Initializing purchase", CompositionScope.getCurrentRequestId());
        // Validate request, setup initial state
        model.put("purchaseFlow", "VALIDATED");
    }
    
    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        // Process business logic in phases
        if ("VALIDATED".equals(model.get("purchaseFlow"))) {
            processPurchasePhase(body, model);
        }
    }
    
    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        // Async tasks after response is sent
        if ("COMPLETED".equals(model.get("purchaseFlow"))) {
            sendNotifications(model);
        }
    }
    
    private void processPurchasePhase(Map<String, Object> body, Map<String, Object> model) {
        // Business logic
    }
    
    private void sendNotifications(Map<String, Object> model) {
        // Background tasks
    }
}
Step 4: Add Reactors for Cross-Context Coordination
java
// shared/composition/reactors/OrderCreationReactor.java
package com.yourapp.shared.composition.reactors;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.yourapp.bounded_contexts.ordering.domain.services.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@CompositionHandler(route = "/purchases", order = 2)
public class OrderCreationReactor implements PostCompositionHandler {

    private final OrderService orderService;
    
    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        // REACT to data from orchestrator
        if ("PROCESSING".equals(model.get("purchaseFlow"))) {
            createOrder(model);
        }
    }
    
    private void createOrder(Map<String, Object> model) {
        // Use domain service to create order
        String userId = (String) model.get("userId");
        var order = orderService.createOrder(new UserId(userId));
        
        // Publish result back to shared model
        model.put("order", Map.of(
            "id", order.getId().getValue(),
            "status", order.getStatus()
        ));
    }
}
Step 5: Configuration
yaml
# application.yml
servicecomposer:
timeout: 10
background-pool-size: 5
enable-request-logging: true

spring:
redis:
host: localhost
port: 6379
Common Patterns & Recipes
Pattern 1: Data Composition
java
// For combining data from multiple contexts in one response
@Component
@CompositionHandler(route = "/product-details", order = 99)
public class ProductDetailsComposer implements GetCompositionHandler {
@Override
public void handleGet(HttpServletRequest request, Map<String, Object> composedModel) {
// Compose final view from multiple data sources
Map<String, Object> product = (Map<String, Object>) composedModel.get("product");
Map<String, Object> inventory = (Map<String, Object>) composedModel.get("inventory");
Map<String, Object> pricing = (Map<String, Object>) composedModel.get("pricing");

        composedModel.put("composedView", Map.of(
            "product", product,
            "availability", inventory,
            "pricing", pricing,
            "canPurchase", canPurchase(product, inventory, pricing)
        ));
    }
}
Pattern 2: Orchestrated Workflow
java
// For complex multi-step processes
@Component
@CompositionHandler(route = "/complex-operation", methods = CompositionHandler.HttpMethod.POST)
public class ComplexOperationOrchestrator implements PostCompositionHandler {

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        model.put("operationFlow", "VALIDATION");
    }
    
    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        String phase = (String) model.get("operationFlow");
        switch (phase) {
            case "VALIDATION" -> processValidation(body, model);
            case "PROCESSING" -> processBusinessLogic(body, model);
            case "CONFIRMATION" -> processConfirmation(body, model);
        }
    }
}
Pattern 3: Error Handling & Compensation
java
@Component
@CompositionHandler(route = "/operations", order = 99) // Always last
public class ErrorHandlingReactor implements PostCompositionHandler {

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        if ("FAILED".equals(model.get("operationFlow"))) {
            compensateFailedOperation(model);
        }
    }
    
    private void compensateFailedOperation(Map<String, Object> model) {
        // Undo previous steps
        // Release resources
        // Update status
    }
}
Adding New Requirements - Template
For LLM/Cursor/Claude: Use this template to implement new features
text
## NEW REQUIREMENT: [Describe the new feature]

### Step 1: Identify Bounded Contexts Involved
- [ ] Context1: [Responsibility]
- [ ] Context2: [Responsibility]
- [ ] Context3: [Responsibility]

### Step 2: Define Domain Models (if new)
java
// bounded_contexts/[context]/domain/models/[NewModel].java
public class NewModel {
    // Domain properties
    // Business logic methods
}
Step 3: Create Domain Services
java
// bounded_contexts/[context]/domain/services/[NewService].java  
@Service
public class NewService {
    // Domain operations
}
Step 4: Implement Composition Handlers
GET Endpoint (if needed)
java
// shared/composition/reactors/[Feature]CompositionHandler.java
@Component
@CompositionHandler(route = "/[route]", order = [order])
public class FeatureCompositionHandler implements GetCompositionHandler {
    // handleGet implementation
}
POST Endpoint (if needed)
java
// shared/composition/orchestrators/[Feature]Orchestrator.java
@Component
@CompositionHandler(route = "/[route]", methods = CompositionHandler.HttpMethod.POST)
public class FeatureOrchestrator implements PostCompositionHandler {
    // onInitialized, onUpdated, onBackgroundWork
}
Step 5: Add Reactors
java
// shared/composition/reactors/[Feature]Reactor.java
@Component
@CompositionHandler(route = "/[route]", order = [order])
public class FeatureReactor implements PostCompositionHandler {
    // React to shared model changes
}
Step 6: Configuration Updates
yaml
# Add any new configuration properties
feature:
  setting: value
Best Practices
1. Keep Bounded Contexts Pure
No @RestController inside bounded contexts

No JSON annotations on domain models

No HTTP concerns in domain services

2. Handler Order Matters
Lower order executes first

Orchestrators typically order=1

Reactors order=2+

Composers order=99 (last)

3. Shared Model Conventions
Use descriptive keys: "user", "order", "payment"

Publish complete data structures

React to presence of keys, not absence

4. Error Handling
Use CompositionContext for error tracking

Implement compensation in error reactors

Don't throw exceptions - use error flags in model

5. Background Work
Use for non-critical tasks

Don't affect HTTP response

Log appropriately for observability

Common Anti-Patterns to Avoid
❌ DON'T: Call services across bounded contexts
java
// WRONG - Direct dependency between contexts
public class OrderReactor {
    private final UserService userService; // From different context
    private final ProductService productService; // From different context
}
✅ DO: Use shared model for communication
java
// CORRECT - React to shared model
public class OrderReactor {
    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> body, Map<String, Object> model) {
        // React to data published by other handlers
        Map<String, Object> user = (Map<String, Object>) model.get("user");
        Map<String, Object> product = (Map<String, Object>) model.get("product");
    }
}
❌ DON'T: Put presentation logic in domain
java
// WRONG - Presentation concerns in domain
public class User {
    @JsonIgnore // NO! Presentation concern
    private String password;
    
    public Map<String, Object> toResponse() { // NO! Presentation method
        return Map.of("id", id, "name", name);
    }
}
✅ DO: Keep domain pure
java
// CORRECT - Pure domain logic
public class User {
    private String password; // No JSON annotations
    
    public boolean canResetPassword() { // Domain logic only
        return isActive() && !isLocked();
    }
}
Testing Template
java
// Test for composition handlers
@SpringBootTest
class PurchaseOrchestratorTest {
    
    @Autowired
    private PurchaseOrchestrator orchestrator;
    
    @Test
    void shouldInitializePurchaseFlow() {
        Map<String, Object> model = new HashMap<>();
        Map<String, Object> body = Map.of("userId", "user-123", "productId", "prod-456");
        
        orchestrator.onInitialized(mockRequest, body, model);
        
        assertEquals("VALIDATED", model.get("purchaseFlow"));
    }
}
Deployment & Monitoring
Health Checks
java
@Component
public class CompositionEngineHealthIndicator implements HealthIndicator {
    // Monitor handler registration and execution
}
Metrics
java
@Component
public class CompositionMetrics {
    // Track handler execution times, errors, etc.
}
This Guide Enables:
New Team Members to understand the architecture quickly

LLM/AI Assistants to generate correct code patterns

Consistent Implementation across the codebase

Easy Feature Addition using proven patterns

Maintainable Evolution of the application


src/main/java/com/example/ecommerce/
├── Application.java
├── shared/
│   └── kernel/
│       ├── EntityId.java
│       └── Money.java
├── bounded_contexts/
│   ├── sales/           ← ShoppingCart, ProductPrice
│   ├── inventory/       ← StockItem, InventoryCartItem  
│   ├── shipping/        ← ShippingOptions, ShippingCartItem
│   ├── marketing/       ← ProductDetails
│   └── finance/         ← Payment processing only
└── interfaces/
└── composition/     ← ALL composition handlers here
├── composers/   ← GET handlers
├── orchestrators/ ← POST handlers  
└── reactors/    ← Cross-context reactors


# E-Commerce System - Closure-Based Architecture Implementation

This implementation showcases how functional programming with closures creates maintainable, testable, and composable code in a real-world e-commerce system.

## Architecture Overview

### Core Principles

1. **Repository Function Factories**: Database operations encapsulated in factory methods returning `Function<>` closures
2. **Pure Business Functions**: Business logic as static methods taking dependencies as function parameters
3. **Closure-Based Dependency Injection**: Services inject function dependencies instead of concrete classes
4. **Result<T, E> Type**: Functional error handling with success/failure patterns
5. **Enhanced Testability**: Functions can be easily mocked without complex frameworks

### Repository Function Factories

```java
@Component
public class InventoryRepositoryFunctions {
    public Function<ProductId, Result<Boolean, String>> createExistsByProductIdFunc() {
        return productId -> {
            try {
                boolean exists = repository.existsByProductId(productId.getValue());
                return Result.success(exists);
            } catch (Exception e) {
                return Result.failure("Failed to check product existence: " + e.getMessage());
            }
        };
    }
}
```

### Pure Business Functions

```java
public class InventoryBusinessFunctions {
    public static Result<InventoryStatus, String> reserveInventory(
            ReserveInventoryCommand command,
            Function<ProductId, Result<Boolean, String>> productExists,
            Function<ProductId, Result<StockItem, String>> findStockItem,
            Function<StockReservationParams, Result<Void, String>> reserveStock) {

        return productExists.apply(command.productId)
            .flatMap(exists -> exists ?
                findStockItem.apply(command.productId) :
                Result.failure("Product does not exist"))
            .flatMap(stockItem -> {
                if (stockItem.getAvailableQuantity() < command.quantity) {
                    return Result.failure("Insufficient stock");
                }
                var params = new StockReservationParams(command.productId, command.quantity);
                return reserveStock.apply(params)
                    .map(v -> new InventoryStatus(stockItem.getAvailableQuantity() - command.quantity));
            });
    }
}
```

### Closure-Based Dependency Injection

```java
@Service
public class InventoryService {
    private final Function<ProductId, Result<Boolean, String>> productExists;
    private final Function<ProductId, Result<StockItem, String>> findStockItem;
    private final Function<StockReservationParams, Result<Void, String>> reserveStock;

    public InventoryService(InventoryRepositoryFunctions repoFuncs) {
        this.productExists = repoFuncs.createExistsByProductIdFunc();
        this.findStockItem = repoFuncs.createFindStockItemFunc();
        this.reserveStock = repoFuncs.createReserveStockFunc();
    }
}
```

## Sequence Diagrams

### Add to Cart Flow - Event-Driven Architecture

```mermaid
sequenceDiagram
    participant Client
    participant AddToCartReactor
    participant SalesService
    participant InventoryService
    participant MarketingService
    participant ShippingService
    participant EventPublisher

    Client->>AddToCartReactor: POST /cart/add
    AddToCartReactor->>SalesService: addToCart(command)
    SalesService->>AddToCartReactor: Result.success(cartItem)

    AddToCartReactor->>EventPublisher: publish(AddToCartCompletedEvent)

    EventPublisher->>InventoryService: handle(AddToCartCompletedEvent)
    InventoryService->>EventPublisher: publish(InventoryAvailableEvent)

    EventPublisher->>MarketingService: handle(AddToCartCompletedEvent)
    MarketingService->>EventPublisher: publish(ProductValidatedEvent)

    EventPublisher->>ShippingService: handle(AddToCartCompletedEvent)
    ShippingService->>EventPublisher: publish(ShippingCalculatedEvent)

    AddToCartReactor->>Client: Success response with composed data
```

### Repository Function Factory Pattern

```mermaid
sequenceDiagram
    participant Service
    participant RepositoryFunctions
    participant JpaRepository
    participant BusinessFunctions

    Service->>RepositoryFunctions: Constructor injection
    RepositoryFunctions->>RepositoryFunctions: Create function factories

    Service->>BusinessFunctions: Call pure business function
    BusinessFunctions->>BusinessFunctions: Execute business logic
    BusinessFunctions->>Service: Function dependency (injected)
    Service->>Service: Execute function closure
    Service->>JpaRepository: Database operation
    JpaRepository->>Service: Result
    Service->>BusinessFunctions: Result wrapped in Result<T,E>
    BusinessFunctions->>Service: Final Result<T,E>
```

## Benefits of Closure-Based Architecture

### 1. **Enhanced Testability**
Functions can be easily mocked without complex mocking frameworks:

```java
@Test
void shouldFailReservationWhenProductDoesNotExist() {
    Function<ProductId, Result<Boolean, String>> mockExists = id -> Result.success(false);
    Function<ProductId, Result<StockItem, String>> mockFind = id -> Result.success(null);
    Function<StockReservationParams, Result<Void, String>> mockReserve = params -> Result.success(null);

    var result = InventoryBusinessFunctions.reserveInventory(command, mockExists, mockFind, mockReserve);

    assertTrue(result.isFailure());
    assertEquals("Product does not exist", result.getError());
}
```

### 2. **Pure Functions**
Business logic is pure and side-effect free, making it predictable and easy to reason about.

### 3. **Functional Error Handling**
The `Result<T, E>` type provides functional error handling with `map`, `flatMap`, `onSuccess`, and `onFailure` operations.

### 4. **Composability**
Functions can be easily composed and combined to create complex workflows.

### 5. **Immutability**
Functional approach encourages immutable data structures and pure transformations.

## Implementation Status

### ✅ **Completed Components:**

- **Result<T, E> Type**: Generic functional error handling
- **Inventory Domain**: Complete closure-based implementation
- **Shipping Domain**: Complete closure-based implementation
- **Marketing Domain**: Closure-based validation
- **Sales Domain**: Closure-based pricing and cart operations
- **Event-Driven Architecture**: Complete AddToCart workflow

### 🏗️ **Architecture Patterns Implemented:**

1. **Repository Function Factories**: All database operations wrapped in functions
2. **Pure Business Functions**: All business logic separated from side effects
3. **Functional Dependency Injection**: Services inject function dependencies
4. **Event-Driven Composition**: Cross-context coordination through events
5. **Result-Based Error Handling**: Functional error handling throughout

## Running the Tests

```bash
# Run all business function tests
mvn test -Dtest=*BusinessFunctionsTest

# Run specific domain tests
mvn test -Dtest=InventoryBusinessFunctionsTest
mvn test -Dtest=ShippingBusinessFunctionsTest
```

## Next Steps

1. **Expand Repository Functions**: Add more entity types (Bank, Role, etc.)
2. **Add More External Validations**: GLEIF LEI validation, Italian Banking Registry ABI checks
3. **Implement Bank Registry**: Using the same closure patterns
4. **Add Event Handling**: Functional event handlers for domain events
5. **Service Composer Integration**: Use closures in composition handlers

#   a g g r e g a t e - c o m p o s i t i o n  
 