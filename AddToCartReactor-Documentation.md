# AddToCartReactor Documentation

## Overview

The **AddToCartReactor** is a shared composition reactor that orchestrates adding products to a shopping cart across multiple bounded contexts in the Service Composer Framework. It implements cross-service validation and coordination between Marketing, Inventory, Shipping, and Sales contexts.

### Key Features
- **Cross-Service Orchestration**: Coordinates validation across 4 bounded contexts
- **Type-Safe Operations**: Uses `TypedCompositionModel` to eliminate casting
- **State-Driven Execution**: Operates based on composition model state
- **Comprehensive Validation**: Validates product availability, inventory, and shipping
- **Error Handling**: Detailed error reporting with specific failure reasons
- **Bounded Context Isolation**: Each service maintains its own domain boundaries

## JSON Request Examples

### Basic Add to Cart Request
```json
POST /api/sales/cart/{cartId}/items
Content-Type: application/x-www-form-urlencoded

cartId=user-session-123&productId=456&quantity=2
```

### Alternative Request Format (JSON Body)
```json
POST /cart/user-session-123/add
Content-Type: application/json

{
  "productId": 456,
  "quantity": 2
}
```

### Request Parameters
- `cartId` (String): Unique identifier for the shopping cart
- `productId` (Long): Product identifier from marketing context
- `quantity` (Integer): Quantity to add to cart

## JSON Response Examples

### Successful Response
```json
{
  "cartId": "user-session-123",
  "status": "ITEM_ADDED",
  "addedProduct": {
    "id": 456,
    "name": "Wireless Bluetooth Headphones",
    "price": 99.99,
    "currency": "USD",
    "category": "Electronics",
    "isActive": true
  },
  "inventoryStatus": {
    "availableQuantity": 45,
    "reservedQuantity": 3
  },
  "shippingEstimate": {
    "estimatedDelivery": "2025-10-05T14:00:00Z",
    "cost": 5.99,
    "currency": "USD",
    "carrier": "FedEx",
    "serviceLevel": "STANDARD"
  },
  "cartSummary": {
    "itemCount": 3,
    "totalAmount": 205.97,
    "currency": "USD"
  }
}
```

### Error Responses

#### Product Not Found
```json
{
  "cartId": "user-session-123",
  "status": "FAILED",
  "error": "Product not found: 999"
}
```

#### Insufficient Inventory
```json
{
  "cartId": "user-session-123",
  "status": "FAILED",
  "error": "Insufficient inventory. Available: 5, Requested: 10"
}
```

#### Product Not Available
```json
{
  "cartId": "user-session-123",
  "status": "FAILED",
  "error": "Product is not available: 456"
}
```

#### Missing Parameters
```json
{
  "cartId": "user-session-123",
  "status": "FAILED",
  "error": "Missing required parameters: cartId, productId, quantity"
}
```

## Sequence Workflow

### Mermaid Sequence Diagram

```mermaid
sequenceDiagram
    participant Client
    participant CartController
    participant CompositionEngine
    participant AddToCartReactor
    participant ProductService
    participant InventoryService
    participant ShippingService
    participant CartService

    Client->>CartController: POST /cart/{cartId}/items<br/>productId=456&quantity=2
    CartController->>CompositionEngine: composePost(request, body)

    CompositionEngine->>AddToCartReactor: onInitialized()
    Note over AddToCartReactor: Setup phase (no-op)

    CompositionEngine->>AddToCartReactor: onUpdated()
    Note over AddToCartReactor: Main orchestration logic

    AddToCartReactor->>AddToCartReactor: Check cartOperationState == "VALIDATING_ITEM"
    AddToCartReactor->>AddToCartReactor: Extract parameters (cartId, productId, quantity)

    AddToCartReactor->>ProductService: getProductDetails(productId)
    ProductService-->>AddToCartReactor: Optional<Product>

    alt Product exists and active
        AddToCartReactor->>InventoryService: getStockItem(productId)
        InventoryService-->>AddToCartReactor: Optional<StockItem>

        alt Sufficient inventory
            AddToCartReactor->>ShippingService: getCartItemShipping(cartId, productId)
            ShippingService-->>AddToCartReactor: ShippingEstimate

            alt Shipping calculation successful
                AddToCartReactor->>CartService: addItemToCart(cartId, productId, quantity)
                CartService-->>AddToCartReactor: Updated Cart

                AddToCartReactor->>AddToCartReactor: Enrich response with validation data
                AddToCartReactor->>CompositionEngine: Update model state to "ITEM_ADDED"
            else No shipping options
                AddToCartReactor->>CompositionEngine: Update model state to "FAILED"<br/>error: "Unable to calculate shipping"
            end
        else Insufficient inventory
            AddToCartReactor->>CompositionEngine: Update model state to "FAILED"<br/>error: "Insufficient inventory"
        end
    else Product not found or inactive
        AddToCartReactor->>CompositionEngine: Update model state to "FAILED"<br/>error: "Product not found/inactive"
    end

    CompositionEngine->>AddToCartReactor: onBackgroundWork()
    Note over AddToCartReactor: No background work needed

    CompositionEngine-->>CartController: CompositionResult
    CartController-->>Client: JSON Response
```

### Detailed Phase Breakdown

The AddToCartReactor follows a sophisticated multi-phase composition workflow:

#### Phase 1: Request Routing
```
HTTP Request → CartController → CompositionEngine → AddToCartReactor
```

#### Phase 2: Composition Engine Phases
```
1. INITIALIZATION Phase
   └── AddToCartReactor.onInitialized() - Setup phase (no-op for add to cart)

2. UPDATE Phase
   └── AddToCartReactor.onUpdated() - Main orchestration logic
       ├── State Check: Validates "cartOperationState" == "VALIDATING_ITEM"
       ├── Parameter Extraction: cartId, productId, quantity
       ├── orchestrateAddToCart() - Cross-service validation
       └── State Update: "ITEM_ADDED" or "FAILED"

3. BACKGROUND Phase (Async)
   └── AddToCartReactor.onBackgroundWork() - No background work needed
```

#### Phase 3: Cross-Service Orchestration Flow
```
VALIDATING_ITEM State
├── Step 1: Marketing Validation
│   └── ProductService.getProductDetails() → Verify product exists & active
├── Step 2: Inventory Validation
│   └── InventoryService.getStockItem() → Check available inventory
├── Step 3: Shipping Calculation
│   └── ShippingService.getCartItemShipping() → Calculate delivery estimates
├── Step 4: Cart Addition
│   └── CartService.addItemToCart() → Add item to cart
└── Step 5: Response Enrichment
    └── Store validation results in composition model
```

## How It Works

### Architecture Pattern
The AddToCartReactor implements the **Reactor Pattern** within the **Service Composer Framework**:

1. **State-Driven Execution**: Only executes when composition model state is "VALIDATING_ITEM"
2. **Independent Operation**: Gets data from request parameters, not from other reactors' state
3. **Cross-Service Coordination**: Orchestrates validation across isolated bounded contexts
4. **Type-Safe Composition**: Uses TypedCompositionModel for safe data access

### Bounded Context Integration

#### Marketing Context
- **Service**: `ProductService.getProductDetails()`
- **Validation**: Product existence and active status
- **Data**: Product information for response enrichment

#### Inventory Context
- **Service**: `InventoryService.getStockItem()`
- **Validation**: Available inventory vs requested quantity
- **Data**: Stock levels for inventory status reporting

#### Shipping Context
- **Service**: `ShippingService.getCartItemShipping()`
- **Validation**: Shipping calculation feasibility
- **Data**: Delivery estimates and costs

#### Sales Context
- **Service**: `CartService.addItemToCart()`
- **Operation**: Actual cart item addition
- **Data**: Updated cart summary

### Error Handling Strategy

1. **Parameter Validation**: Checks required parameters exist and are valid numbers
2. **Service Validation**: Each service call wrapped in try-catch with specific error messages
3. **State Management**: Updates composition model state to "FAILED" on any error
4. **Logging**: Comprehensive logging at INFO/DEBUG for success, WARN/ERROR for failures
5. **Graceful Degradation**: Returns detailed error information without exposing internal details

### Thread Safety
- Uses `ThreadLocal` context propagation for request-scoped data
- Composition model is thread-safe `ConcurrentHashMap`
- No shared mutable state between reactor instances

## Final Thoughts

### Strengths
1. **Clean Architecture**: Maintains bounded context isolation while enabling cross-service orchestration
2. **Type Safety**: TypedCompositionModel eliminates casting errors and improves maintainability
3. **Comprehensive Validation**: Validates all aspects (product, inventory, shipping) before cart addition
4. **Error Resilience**: Detailed error handling with specific failure reasons
5. **Performance**: Efficient validation chain stops at first failure
6. **Observability**: Rich logging and execution tracing through CompositionContext

### Design Philosophy
The AddToCartReactor embodies the **Service Composer Framework** principles:
- **Composition over Inheritance**: Orchestrates existing services rather than creating monolithic logic
- **Single Responsibility**: Each reactor handles one cross-cutting concern
- **Dependency Injection**: Clean separation through constructor injection
- **Functional Programming**: Pure business functions with side-effect isolation

### Production Readiness
- **Monitoring**: Integrates with composition engine's execution tracing
- **Scalability**: Stateless design supports horizontal scaling
- **Testing**: Isolated unit tests possible through dependency injection
- **Maintenance**: Clear separation of concerns enables independent evolution

## Improvements & Future Enhancements

### 1. Asynchronous Processing
```java
// Current: Synchronous validation
boolean itemAdded = orchestrateAddToCart(cartId, productId, quantity, model);

// Future: Async validation with CompletableFuture
CompletableFuture<Boolean> validation = CompletableFuture
    .supplyAsync(() -> validateProduct(prodId))
    .thenCombine(validateInventory(prodId, quantity), (product, inventory) -> product && inventory)
    .thenCombine(validateShipping(cartIdObj, prodId), (prev, shipping) -> prev && shipping)
    .thenApply(valid -> valid ? addToCart(cartIdObj, prodId, quantity) : false);
```

### 2. Circuit Breaker Pattern
```java
@CircuitBreaker(name = "inventoryService", fallbackMethod = "fallbackInventoryCheck")
public Optional<StockItem> getStockItem(ProductId productId) {
    return inventoryRepository.findByProductId(productId);
}

public Optional<StockItem> fallbackInventoryCheck(ProductId productId, Exception e) {
    log.warn("Inventory service unavailable, using cached data for {}", productId);
    return getCachedStockItem(productId);
}
```

### 3. Event-Driven Architecture
```java
// Publish events for downstream processing
if (itemAdded) {
    eventPublisher.publish(new ItemAddedToCartEvent(cartId, productId, quantity));
    eventPublisher.publish(new InventoryReservedEvent(productId, quantity));
}
```

### 4. Caching Layer
```java
@Cacheable(value = "productDetails", key = "#productId.value")
public Optional<Product> getProductDetails(ProductId productId) {
    return productRepository.findById(productId);
}

@Cacheable(value = "inventoryStatus", key = "#productId.value")
public Optional<StockItem> getStockItem(ProductId productId) {
    return inventoryRepository.findByProductId(productId);
}
```

### 5. Metrics and Monitoring
```java
@Timed(value = "add_to_cart.duration", percentiles = {0.5, 0.95, 0.99})
@Counted(value = "add_to_cart.total", extraTags = {"result", "success"})
public boolean orchestrateAddToCart(String cartId, Long productId, int quantity, TypedCompositionModel model) {
    // Implementation with automatic metrics collection
}
```

### 6. Configuration-Driven Validation
```yaml
cart:
  validation:
    maxQuantity: 99
    requireShipping: true
    allowBackorders: false
  services:
    inventory:
      timeout: 5000ms
    shipping:
      timeout: 3000ms
```

### 7. Batch Operations Support
```java
@PostMapping("/{cartId}/items/batch")
public ResponseEntity<Map<String, Object>> addItemsBatch(
        @PathVariable String cartId,
        @RequestBody List<CartItemRequest> items) {
    // Validate and add multiple items in optimized batch
}
```

### 8. Advanced Shipping Logic
```java
// Multi-carrier shipping options
List<ShippingOption> options = shippingService.getShippingOptions(cartIdObj, prodId);
ShippingOption bestOption = options.stream()
    .filter(option -> option.getCost().compareTo(maxShippingCost) <= 0)
    .min(Comparator.comparing(ShippingOption::getEstimatedDelivery))
    .orElseThrow(() -> new ShippingCalculationException("No viable shipping options"));
```

### 9. Inventory Reservation Strategy
```java
// Soft vs Hard reservation
enum ReservationType { SOFT, HARD }

public ReservationResult reserveInventory(ProductId productId, int quantity, ReservationType type) {
    if (type == ReservationType.SOFT) {
        // Temporary reservation with timeout
        return softReserve(productId, quantity, Duration.ofMinutes(15));
    } else {
        // Permanent reservation until order completion
        return hardReserve(productId, quantity);
    }
}
```

### 10. A/B Testing Framework
```java
// Route to different validation strategies
@ConditionalOnProperty(name = "cart.validation.strategy", havingValue = "experimental")
public class ExperimentalAddToCartReactor extends AddToCartReactor {
    // Alternative validation logic for A/B testing
}
```

These improvements would enhance reliability, performance, and maintainability while preserving the core architectural principles of bounded contexts and service composition.

---

# Checkout & Payment System Documentation

## Overview

The **Checkout & Payment System** implements a sophisticated purchase orchestration flow using the Service Composer Framework. It coordinates across multiple bounded contexts (Sales, Inventory, Finance) with built-in compensation logic for failure scenarios.

### Key Features
- **Saga Pattern Implementation**: Multi-step transaction with compensation
- **Bounded Context Coordination**: Sales, Inventory, and Finance contexts
- **Compensation Logic**: Automatic rollback on failures
- **State-Driven Orchestration**: Sequential processing with state transitions
- **Type-Safe Operations**: Uses `TypedCompositionModel` throughout
- **Comprehensive Validation**: Business rules and data integrity checks

## Purchase Flow Architecture

### Core Components

#### 1. PurchaseOrchestrator
- **Location**: `shared/composition/orchestrators/PurchaseOrchestrator.java`
- **Role**: Initiates and monitors the entire purchase flow
- **Route**: `/purchases` (POST)
- **Order**: 0 (first in sequence)

#### 2. OrderValidationReactor
- **Location**: `sales/infrastructure/reactors/OrderValidationReactor.java`
- **Role**: Validates cart, items, and payment method
- **Route**: `/purchases`
- **Order**: 1

#### 3. InventoryCommitmentReactor
- **Location**: `inventory/infrastructure/reactors/InventoryCommitmentReactor.java`
- **Role**: Reserves inventory for validated orders
- **Route**: `/purchases`
- **Order**: 2

#### 4. PaymentProcessingReactor
- **Location**: `finance/infrastructure/reactors/PaymentProcessingReactor.java`
- **Role**: Processes payment after inventory commitment
- **Route**: `/purchases`
- **Order**: 3

#### 5. OrderCompletionReactor
- **Location**: `sales/infrastructure/reactors/OrderCompletionReactor.java`
- **Role**: Finalizes order and converts reservations to sales
- **Route**: `/purchases`
- **Order**: 4

## JSON Request Examples

### Complete Checkout Request
```json
POST /purchases
Content-Type: application/json

{
  "cartId": "user-session-123",
  "paymentMethod": "CREDIT_CARD",
  "cardDetails": {
    "number": "4111111111111111",
    "expiryMonth": "12",
    "expiryYear": "2025",
    "cvv": "123",
    "holderName": "John Doe"
  },
  "billingAddress": {
    "street": "123 Main St",
    "city": "Anytown",
    "state": "CA",
    "zipCode": "12345",
    "country": "USA"
  },
  "shippingAddress": {
    "street": "123 Main St",
    "city": "Anytown",
    "state": "CA",
    "zipCode": "12345",
    "country": "USA"
  }
}
```

### Alternative Request Format (Form Data)
```json
POST /purchases
Content-Type: application/x-www-form-urlencoded

cartId=user-session-123&paymentMethod=CREDIT_CARD
```

## JSON Response Examples

### Successful Purchase Completion
```json
{
  "orderId": "ORD-1647123456789-456",
  "purchaseState": "COMPLETED",
  "orderSummary": {
    "orderId": "ORD-1647123456789-456",
    "status": "COMPLETED",
    "completedAt": "2025-09-30T19:30:45Z",
    "itemCount": 3,
    "totalAmount": 299.97,
    "currency": "USD",
    "paymentId": "PAY-789",
    "transactionId": "txn_abc123"
  },
  "payment": {
    "id": "PAY-789",
    "transactionId": "txn_abc123",
    "amount": 299.97,
    "currency": "USD",
    "status": "COMPLETED",
    "processedAt": "2025-09-30T19:30:40Z"
  },
  "inventoryReservations": [
    {
      "productId": 456,
      "quantity": 2,
      "status": "CONVERTED_TO_SALE"
    },
    {
      "productId": 789,
      "quantity": 1,
      "status": "CONVERTED_TO_SALE"
    }
  ]
}
```

### Validation Failure Response
```json
{
  "orderId": "ORD-1647123456789-456",
  "purchaseState": "FAILED",
  "error": "Order validation failed",
  "validationError": "Cart is empty"
}
```

### Payment Failure with Compensation
```json
{
  "orderId": "ORD-1647123456789-456",
  "purchaseState": "FAILED",
  "error": "Payment processing failed",
  "needsCompensation": true,
  "refundedPayment": {
    "id": "REF-101",
    "originalTransactionId": "txn_abc123",
    "amount": 299.97,
    "currency": "USD",
    "status": "COMPLETED"
  }
}
```

## Complete Sequence Workflow

### Mermaid Sequence Diagram

```mermaid
sequenceDiagram
    participant Client
    participant PurchaseOrchestrator
    participant OrderValidationReactor
    participant InventoryCommitmentReactor
    participant PaymentProcessingReactor
    participant OrderCompletionReactor

    Client->>PurchaseOrchestrator: POST /purchases<br/>cartId=user-session-123<br/>paymentMethod=CREDIT_CARD

    PurchaseOrchestrator->>PurchaseOrchestrator: onInitialized()
    Note over PurchaseOrchestrator: Initialize state: VALIDATING_ORDER<br/>Generate orderId, requestId

    PurchaseOrchestrator->>OrderValidationReactor: onUpdated()
    OrderValidationReactor->>OrderValidationReactor: Check purchaseState == VALIDATING_ORDER
    OrderValidationReactor->>CartService: getCart(cartId)
    CartService-->>OrderValidationReactor: Cart details
    OrderValidationReactor->>OrderValidationReactor: Validate cart items & payment method

    alt Validation successful
        OrderValidationReactor->>PurchaseOrchestrator: Update state to ORDER_VALIDATED
        PurchaseOrchestrator->>InventoryCommitmentReactor: onUpdated()
        InventoryCommitmentReactor->>InventoryCommitmentReactor: Check purchaseState == ORDER_VALIDATED
        InventoryCommitmentReactor->>CartService: getCart(cartId)
        CartService-->>InventoryCommitmentReactor: Cart items
        loop For each cart item
            InventoryCommitmentReactor->>InventoryService: reserveInventory(productId, quantity)
            InventoryService-->>InventoryCommitmentReactor: Reserved StockItem
        end

        alt Inventory available
            InventoryCommitmentReactor->>PurchaseOrchestrator: Update state to INVENTORY_COMMITTED
            PurchaseOrchestrator->>PaymentProcessingReactor: onUpdated()
            PaymentProcessingReactor->>PaymentProcessingReactor: Check purchaseState == INVENTORY_COMMITTED
            PaymentProcessingReactor->>PaymentService: processPayment(request)
            PaymentService-->>PaymentProcessingReactor: Payment result

            alt Payment successful
                PaymentProcessingReactor->>PurchaseOrchestrator: Update state to PAYMENT_PROCESSED
                PurchaseOrchestrator->>OrderCompletionReactor: onUpdated()
                OrderCompletionReactor->>OrderCompletionReactor: Check purchaseState == PAYMENT_PROCESSED
                OrderCompletionReactor->>OrderCompletionReactor: Convert reservations to sales
                OrderCompletionReactor->>CartService: clearCart(cartId)
                OrderCompletionReactor->>OrderCompletionReactor: Create order record
                OrderCompletionReactor->>PurchaseOrchestrator: Update state to COMPLETED

                PurchaseOrchestrator->>PurchaseOrchestrator: onBackgroundWork()
                Note over PurchaseOrchestrator: Send confirmation email<br/>Update analytics<br/>Cleanup temp data

                PurchaseOrchestrator-->>Client: Success response with order summary
            else Payment failed
                PaymentProcessingReactor->>PaymentProcessingReactor: compensate()
                PaymentProcessingReactor->>PaymentService: processRefund()
                PaymentProcessingReactor->>PurchaseOrchestrator: Update state to FAILED
                PurchaseOrchestrator-->>Client: Payment failure response
            end
        else Insufficient inventory
            InventoryCommitmentReactor->>InventoryCommitmentReactor: compensate()
            InventoryCommitmentReactor->>InventoryService: releaseReservation()
            InventoryCommitmentReactor->>PurchaseOrchestrator: Update state to FAILED
            PurchaseOrchestrator-->>Client: Inventory failure response
        end
    else Validation failed
        OrderValidationReactor->>PurchaseOrchestrator: Update state to FAILED
        PurchaseOrchestrator-->>Client: Validation failure response
    end
```

### State Transition Flow

```
VALIDATING_ORDER
    ├── Success → ORDER_VALIDATED
    └── Failure → FAILED (validation error)

ORDER_VALIDATED
    ├── Success → INVENTORY_COMMITTED
    └── Failure → FAILED (insufficient inventory)

INVENTORY_COMMITTED
    ├── Success → PAYMENT_PROCESSED
    └── Failure → FAILED (payment error) + Compensation

PAYMENT_PROCESSED
    ├── Success → COMPLETED
    └── Failure → FAILED (completion error) + Compensation

COMPLETED
    └── Background: Email, Analytics, Cleanup

FAILED
    └── Compensation: Rollback reservations, process refunds
```

## How It Works

### Saga Pattern Implementation

The checkout system implements the **Saga Pattern** for distributed transactions:

1. **Sequential Processing**: Each step depends on the success of the previous step
2. **Compensation Logic**: Failed steps trigger rollback of completed steps
3. **State Management**: Central state machine tracks progress and failures
4. **Isolation**: Each bounded context maintains its own data integrity

### Bounded Context Responsibilities

#### Sales Context
- **OrderValidationReactor**: Cart validation, business rules
- **OrderCompletionReactor**: Order finalization, cart cleanup

#### Inventory Context
- **InventoryCommitmentReactor**: Stock reservation and release

#### Finance Context
- **PaymentProcessingReactor**: Payment processing and refunds

#### Shared Orchestration
- **PurchaseOrchestrator**: Flow coordination and monitoring

### Compensation Strategy

#### Inventory Compensation
```java
// When payment fails, release reserved inventory
public void compensate(TypedCompositionModel model) {
    var reservations = model.get("inventoryReservations", List.class);
    if (reservations.isPresent()) {
        rollbackReservations(reservations.get());
        model.remove("inventoryReservations");
    }
}
```

#### Payment Compensation
```java
// When subsequent steps fail, process refund
public void compensate(TypedCompositionModel model) {
    var payment = model.get("payment", Payment.class);
    if (payment.isPresent()) {
        var refundedPayment = paymentService.processRefund(orderId);
        model.put("refundedPayment", refundedPayment);
    }
}
```

### Error Handling Strategy

1. **Graceful Degradation**: Failed steps don't crash the entire system
2. **Detailed Logging**: Each step logs success/failure with context
3. **State Persistence**: Failed states are preserved for debugging
4. **Compensation Triggers**: Automatic rollback on any step failure
5. **Background Cleanup**: Non-critical tasks don't block success

### Thread Safety & Concurrency

- **ThreadLocal Context**: Request-scoped data isolation
- **ConcurrentHashMap**: Thread-safe composition model
- **Sequential Execution**: No parallel processing within a single purchase
- **Background Tasks**: Async cleanup and notifications

## Production Considerations

### Monitoring & Observability
- **State Transition Tracking**: Monitor purchase flow progress
- **Error Rate Monitoring**: Alert on compensation triggers
- **Performance Metrics**: Track step completion times
- **Business Metrics**: Conversion rates, abandonment rates

### Scalability Considerations
- **Stateless Reactors**: Horizontal scaling support
- **Database Transactions**: Proper isolation levels
- **Queue Integration**: Async processing for high volume
- **Caching Strategy**: Product/inventory data caching

### Security Considerations
- **PCI Compliance**: Secure payment data handling
- **Input Validation**: Comprehensive request validation
- **Audit Logging**: Complete transaction audit trail
- **Rate Limiting**: Prevent abuse and DoS attacks

## Testing Strategy

### Unit Testing
- **Reactor Isolation**: Test each reactor independently
- **Mock Services**: Mock external dependencies
- **State Verification**: Verify state transitions
- **Compensation Testing**: Test rollback scenarios

### Integration Testing
- **End-to-End Flows**: Complete purchase scenarios
- **Failure Injection**: Test compensation logic
- **Performance Testing**: Load testing with concurrent purchases
- **Database Testing**: Verify data consistency

### Contract Testing
- **Service Boundaries**: Verify bounded context contracts
- **API Compatibility**: Ensure service interface stability
- **Data Schema**: Validate data structure contracts

This checkout and payment system provides a robust, scalable, and maintainable solution for e-commerce purchase processing with comprehensive error handling and compensation capabilities.</content>
<parameter name="filePath">c:\Users\alseny\Desktop\react projects\all-our-aggregate\AddToCartReactor-Documentation.md