# E-Commerce System - Closure-Based Architecture Implementation

This implementation demonstrates functional programming patterns with closures in a real e-commerce system. The architecture uses **Repository Function Factories**, **Pure Business Functions**, and **Closure-Based Dependency Injection** to create highly testable and composable code.

## Architecture Overview

### Core Principles

1. **Repository Function Factories**: Database operations encapsulated in factory methods returning `Function<>` closures
2. **Pure Business Functions**: Business logic as static methods taking dependencies as function parameters
3. **Closure-Based Dependency Injection**: Services inject function dependencies instead of concrete classes
4. **Result<T, E> Type**: Functional error handling with success/failure patterns
5. **Enhanced Testability**: Functions can be easily mocked without complex frameworks

### 1. Repository Function Factories

Repository operations are encapsulated in factory methods that return `Function<>` closures:

```java
@Component
public class InventoryRepositoryFunctions {
    private final JpaInventoryRepository repository;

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

    public Function<StockReservationParams, Result<Void, String>> createReserveStockFunc() {
        return params -> {
            try {
                repository.reserveStock(params.productId.getValue(), params.quantity);
                return Result.success(null);
            } catch (Exception e) {
                return Result.failure("Failed to reserve stock: " + e.getMessage());
            }
        };
    }
}
```

### 2. Pure Business Functions

Business logic is implemented as pure functions that take dependencies as parameters:

```java
public class InventoryBusinessFunctions {
    public static Result<InventoryStatus, String> reserveInventory(
            ReserveInventoryCommand command,
            Function<ProductId, Result<Boolean, String>> productExists,
            Function<ProductId, Result<StockItem, String>> findStockItem,
            Function<StockReservationParams, Result<Void, String>> reserveStock) {

        // Pure business logic - no side effects
        return productExists.apply(command.productId)
            .flatMap(exists -> {
                if (!exists) {
                    return Result.failure("Product does not exist");
                }
                return findStockItem.apply(command.productId);
            })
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

### 3. Closure-Based Dependency Injection

Services inject functions instead of concrete dependencies:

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

    public Result<InventoryStatus, String> reserveInventory(ReserveInventoryCommand command) {
        return InventoryBusinessFunctions.reserveInventory(
            command, productExists, findStockItem, reserveStock);
    }
}
```

## Sequence Diagrams

### Add to Cart Flow - Closure-Based Architecture

```mermaid
sequenceDiagram
    participant Client
    participant AddToCartReactor
    participant SalesService
    participant InventoryService
    participant MarketingService
    participant ShippingService
    participant SalesBusinessFunctions
    participant InventoryBusinessFunctions
    participant MarketingBusinessFunctions
    participant ShippingBusinessFunctions

    Client->>AddToCartReactor: POST /cart/add
    AddToCartReactor->>SalesService: addToCart(command)
    SalesService->>SalesBusinessFunctions: addToCart(command, pricingFunc, cartFunc)

    SalesBusinessFunctions->>SalesBusinessFunctions: Validate product exists
    SalesBusinessFunctions->>SalesBusinessFunctions: Get product price
    SalesBusinessFunctions->>SalesBusinessFunctions: Add to cart logic

    SalesService->>AddToCartReactor: Result.success(cartItem)
    AddToCartReactor->>AddToCartReactor: Publish AddToCartCompletedEvent

    AddToCartReactor->>InventoryService: reserveInventory(command)
    InventoryService->>InventoryBusinessFunctions: reserveInventory(command, existsFunc, findFunc, reserveFunc)

    InventoryBusinessFunctions->>InventoryBusinessFunctions: Check product exists
    InventoryBusinessFunctions->>InventoryBusinessFunctions: Find stock item
    InventoryBusinessFunctions->>InventoryBusinessFunctions: Reserve stock

    AddToCartReactor->>MarketingService: validateProduct(command)
    MarketingService->>MarketingBusinessFunctions: validateProduct(command, validationFunc)

    AddToCartReactor->>ShippingService: calculateShipping(command)
    ShippingService->>ShippingBusinessFunctions: calculateShipping(command, existsFunc, optionsFunc, saveFunc)

    ShippingBusinessFunctions->>ShippingBusinessFunctions: Check product shipping config
    ShippingBusinessFunctions->>ShippingBusinessFunctions: Get shipping options
    ShippingBusinessFunctions->>ShippingBusinessFunctions: Calculate and save shipping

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

### Event-Driven Composition Flow

```mermaid
sequenceDiagram
    participant AddToCartReactor
    participant DomainEventPublisher
    participant EventHandlers
    participant InventoryAvailabilityHandler
    participant MarketingProductValidationHandler
    participant ShippingCostCalculationHandler

    AddToCartReactor->>DomainEventPublisher: publish(AddToCartCompletedEvent)
    DomainEventPublisher->>EventHandlers: Notify all handlers

    EventHandlers->>InventoryAvailabilityHandler: handle(event)
    InventoryAvailabilityHandler->>InventoryService: checkAvailability(productId)
    InventoryAvailabilityHandler->>DomainEventPublisher: publish(InventoryAvailableEvent)

    EventHandlers->>MarketingProductValidationHandler: handle(event)
    MarketingProductValidationHandler->>MarketingService: validateProduct(productId)
    MarketingProductValidationHandler->>DomainEventPublisher: publish(ProductValidatedEvent)

    EventHandlers->>ShippingCostCalculationHandler: handle(event)
    ShippingCostCalculationHandler->>ShippingService: calculateShipping(cartId, productId)
    ShippingCostCalculationHandler->>DomainEventPublisher: publish(ShippingCalculatedEvent)

    DomainEventPublisher->>AddToCartReactor: All events processed
    AddToCartReactor->>AddToCartReactor: Compose final response
```

## Benefits of Closure-Based Architecture

### 1. **Enhanced Testability**
Functions can be easily mocked without complex mocking frameworks:

```java
@Test
void shouldFailReservationWhenProductDoesNotExist() {
    // Mock dependencies as simple functions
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

### 3. **Dependency Injection Without DI Framework**
Dependencies are injected as functions, eliminating the need for complex DI configuration.

### 4. **Composability**
Functions can be easily composed and combined to create complex workflows.

### 5. **Immutability**
Functional approach encourages immutable data structures and pure transformations.

## Result<T, E> Type for Functional Error Handling

The `Result<T, E>` type provides functional error handling:

```java
public class Result<T, E> {
    private final T value;
    private final E error;
    private final boolean success;

    public static <T, E> Result<T, E> success(T value) {
        return new Result<>(value, null, true);
    }

    public static <T, E> Result<T, E> failure(E error) {
        return new Result<>(null, error, false);
    }

    public <U> Result<U, E> map(Function<T, U> mapper) {
        return success ? Result.success(mapper.apply(value)) : Result.failure(error);
    }

    public <U> Result<U, E> flatMap(Function<T, Result<U, E>> mapper) {
        return success ? mapper.apply(value) : Result.failure(error);
    }

    public Result<T, E> onSuccess(Consumer<T> consumer) {
        if (success) consumer.accept(value);
        return this;
    }

    public Result<T, E> onFailure(Consumer<E> consumer) {
        if (!success) consumer.accept(error);
        return this;
    }
}
```

## Implementation Status

### ✅ **Completed Components:**

- **Result<T, E> Type**: Generic functional error handling
- **Inventory Domain**: Complete closure-based implementation
  - `InventoryRepositoryFunctions` - Function factories for database operations
  - `InventoryBusinessFunctions` - Pure business logic
  - `InventoryService` - Closure-based dependency injection
- **Shipping Domain**: Complete closure-based implementation
  - `ShippingRepositoryFunctions` - Function factories for shipping operations
  - `ShippingBusinessFunctions` - Pure shipping calculation logic
  - `ShippingService` - Functional dependency injection
- **Marketing Domain**: Closure-based validation
  - `MarketingBusinessFunctions` - Pure validation functions
  - `MarketingProductService` - Functional dependency injection
- **Sales Domain**: Closure-based pricing and cart operations
  - `SalesBusinessFunctions` - Pure sales logic
  - `SalesProductService` - Functional dependency injection
- **Event-Driven Architecture**: Complete AddToCart workflow
  - `AddToCartReactor` - Coordinates cross-context operations
  - Event handlers for inventory, marketing, and shipping
  - Domain event publishing and handling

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
mvn test -Dtest=SalesBusinessFunctionsTest
mvn test -Dtest=MarketingBusinessFunctionsTest

# Run integration tests
mvn test -Dtest=*ServiceTest
```

## Testing Strategy

### Unit Testing Pure Functions
```java
@Test
void shouldCalculateShippingCost() {
    // Arrange
    var command = new CalculateShippingCommand(productId, cartId, address);
    var mockExists = productId -> Result.success(true);
    var mockOptions = productId -> Result.success(List.of(standardOption));
    var mockSave = params -> Result.success(null);

    // Act
    var result = ShippingBusinessFunctions.calculateShipping(
        command, mockExists, mockOptions, mockSave);

    // Assert
    assertTrue(result.isSuccess());
    assertEquals(expectedCost, result.getValue().cost());
}
```

### Integration Testing Services
```java
@SpringBootTest
class InventoryServiceIntegrationTest {
    @Autowired
    private InventoryService service;

    @Test
    void shouldReserveStock() {
        var command = new ReserveInventoryCommand(productId, 5);

        var result = service.reserveInventory(command);

        assertTrue(result.isSuccess());
        // Verify database state
    }
}
```

## Performance Characteristics

### Advantages:
- **Lazy Evaluation**: Functions only execute when called
- **Memory Efficient**: No object instantiation overhead for unused dependencies
- **Test Performance**: Fast unit tests without Spring context
- **Composability**: Easy to combine and reuse functions

### Considerations:
- **Function Creation**: Factory methods create new function instances
- **Memory Usage**: Each service holds multiple function references
- **Debugging**: Stack traces may be more complex with functional composition

## Migration Path

This architecture was implemented through systematic refactoring:

1. **Phase 1**: Created `Result<T, E>` type for functional error handling
2. **Phase 2**: Implemented repository function factories for each domain
3. **Phase 3**: Converted business logic to pure functions
4. **Phase 4**: Refactored services to use functional dependency injection
5. **Phase 5**: Updated event handlers and reactors for closure-based services
6. **Phase 6**: Comprehensive testing and validation

## Future Enhancements

1. **Add More Domains**: Extend closure patterns to finance and other bounded contexts
2. **Circuit Breaker Functions**: Add resilience patterns to function factories
3. **Metrics and Monitoring**: Add functional interfaces for observability
4. **Caching Functions**: Implement caching decorators for expensive operations
5. **Async Functions**: Add reactive programming support with `CompletableFuture<Result<T, E>>`

This implementation showcases how functional programming with closures creates maintainable, testable, and composable code in a real-world e-commerce system.