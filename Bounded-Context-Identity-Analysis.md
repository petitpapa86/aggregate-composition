# Bounded Context Identity: The Product ID Problem

## The Issue You Identified

You're absolutely correct! Each bounded context **should have its own product identity** in their database schema. The current implementation violates Domain-Driven Design principles by forcing all contexts to use the same `ProductId` type from the Sales context.

## Current Problem

### ❌ **Shared Identity Violation**
All bounded contexts are importing and using the **same** `ProductId`:

```java
// ❌ WRONG: All contexts using Sales ProductId
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;

// Used in Marketing, Inventory, Shipping, Sales contexts
private final ProductId productId; // Same type everywhere!
```

### ❌ **Database Schema Coupling**
This forces all database schemas to use the same product ID format, when they should be independent:

```sql
-- ❌ All tables using same product_id format
-- sales.cart_items.product_id
-- marketing.products.id  
-- inventory.stock_items.product_id
-- shipping.product_options.product_id
-- All must use the same ID format!
```

## The Correct DDD Approach

### ✅ **Context-Specific Identities**
Each bounded context should define its own identity types:

```java
// ✅ CORRECT: Each context has its own identity
package com.servicecomposer.bounded_contexts.sales.domain.models;
public class SalesProductId extends EntityId {
    // Sales-specific product identity
}

// Marketing context
package com.servicecomposer.bounded_contexts.marketing.domain.models;
public class MarketingProductId extends EntityId {
    // Marketing-specific product identity
}

// Inventory context  
package com.servicecomposer.bounded_contexts.inventory.domain.models;
public class InventoryProductId extends EntityId {
    // Inventory-specific product identity
}

// Shipping context
package com.servicecomposer.bounded_contexts.shipping.domain.models;
public class ShippingProductId extends EntityId {
    // Shipping-specific product identity
}
```

### ✅ **Independent Database Schemas**
Each context can now have its own product ID format:

```sql
-- ✅ Sales context schema
CREATE TABLE sales.cart_items (
    id BIGINT PRIMARY KEY,
    sales_product_id VARCHAR(50) NOT NULL, -- Sales format: "SALES-123"
    quantity INT NOT NULL
);

-- ✅ Marketing context schema  
CREATE TABLE marketing.products (
    id BIGINT PRIMARY KEY,
    marketing_product_id VARCHAR(50) NOT NULL, -- Marketing format: "MKT-456"
    name VARCHAR(255) NOT NULL
);

-- ✅ Inventory context schema
CREATE TABLE inventory.stock_items (
    id BIGINT PRIMARY KEY,
    inventory_product_id VARCHAR(50) NOT NULL, -- Inventory format: "INV-789"
    available_quantity INT NOT NULL
);

-- ✅ Shipping context schema
CREATE TABLE shipping.product_options (
    id BIGINT PRIMARY KEY,
    shipping_product_id VARCHAR(50) NOT NULL, -- Shipping format: "SHIP-101"
    weight_kg DECIMAL(5,2)
);
```

## Identity Correlation Solution

### Option 1: **Correlation Table** (Recommended)
Create a mapping table that correlates identities across contexts:

```java
@Entity
@Table(name = "product_identity_correlation")
public class ProductIdentityCorrelation {
    @Id
    private Long id;

    @Column(name = "sales_product_id")
    private String salesProductId;

    @Column(name = "marketing_product_id")
    private String marketingProductId;

    @Column(name = "inventory_product_id")
    private String inventoryProductId;

    @Column(name = "shipping_product_id")
    private String shippingProductId;

    // Correlation methods
    public Optional<String> getMarketingId() {
        return Optional.ofNullable(marketingProductId);
    }

    public Optional<String> getInventoryId() {
        return Optional.ofNullable(inventoryProductId);
    }
}
```

### Option 2: **Shared Correlation ID**
Use a shared correlation identifier:

```java
public class ProductCorrelationId extends EntityId {
    // Shared correlation ID: "CORR-12345"
    // Used only for cross-context correlation
}

@Entity
@Table(name = "product_correlations")
public class ProductCorrelation {
    @Id
    private ProductCorrelationId correlationId;

    @Column(name = "sales_product_id")
    private SalesProductId salesId;

    @Column(name = "marketing_product_id")
    private MarketingProductId marketingId;

    // Translation methods
    public SalesProductId toSalesId() { return salesId; }
    public MarketingProductId toMarketingId() { return marketingId; }
}
```

## Anti-Corruption Layer Implementation

### Context Adapters
Create adapters to translate between context identities:

```java
// ✅ Sales to Marketing Adapter
@Component
public class SalesToMarketingAdapter {

    private final ProductCorrelationRepository correlationRepo;

    public MarketingProductId translateToMarketing(SalesProductId salesId) {
        return correlationRepo.findBySalesId(salesId)
            .map(ProductCorrelation::getMarketingId)
            .orElseThrow(() -> new ProductNotFoundException(salesId));
    }

    public SalesProductId translateToSales(MarketingProductId marketingId) {
        return correlationRepo.findByMarketingId(marketingId)
            .map(ProductCorrelation::getSalesId)
            .orElseThrow(() -> new ProductNotFoundException(marketingId));
    }
}

// ✅ Marketing Context Service (now properly isolated)
@Service
public class MarketingProductService {

    private final MarketingProductRepository repository;
    private final SalesToMarketingAdapter adapter;

    public Optional<MarketingProductDetails> getProduct(MarketingProductId productId) {
        return repository.findById(productId);
    }

    // Cross-context operation with proper translation
    public void updateProductRating(SalesProductId salesId, Rating rating) {
        MarketingProductId marketingId = adapter.translateToMarketing(salesId);
        repository.findById(marketingId).ifPresent(product -> {
            product.updateRating(rating);
            repository.save(product);
        });
    }
}
```

## Refactored AddToCartReactor

### Event-Driven Approach with Identity Translation

```java
@Component
@CompositionHandler(route = "/cart/{cartId}/add", order = 1)
public class AddToCartReactor implements PostCompositionHandler {

    private final ApplicationEventPublisher eventPublisher;
    private final SalesToMarketingAdapter marketingAdapter;
    private final SalesToInventoryAdapter inventoryAdapter;
    private final SalesToShippingAdapter shippingAdapter;
    private final CartService cartService;

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);

        if (!"VALIDATING_ITEM".equals(model.getRequiredString("cartOperationState"))) {
            return;
        }

        SalesProductId salesProductId = SalesProductId.of(
            Long.parseLong(request.getParameter("productId"))
        );

        // Step 1: Validate product exists (Marketing context)
        MarketingProductId marketingId = marketingAdapter.translateToMarketing(salesProductId);
        ProductValidationRequested event = new ProductValidationRequested(
            marketingId, salesProductId, Integer.parseInt(request.getParameter("quantity"))
        );
        eventPublisher.publishEvent(event);

        // The rest happens asynchronously through event listeners
        model.put("cartOperationState", "VALIDATION_INITIATED");
    }
}

// ✅ Event Listeners in respective contexts
@Component
public class ProductValidationHandler {

    @EventListener
    public void handleProductValidation(ProductValidationRequested event) {
        // In Marketing context - validate product
        boolean isValid = marketingService.isProductAvailable(event.getMarketingProductId());

        if (isValid) {
            eventPublisher.publishEvent(new ProductValidatedEvent(event));
        } else {
            eventPublisher.publishEvent(new ProductValidationFailedEvent(event, "Product not available"));
        }
    }
}

@Component
public class InventoryReservationHandler {

    @EventListener
    public void handleProductValidated(ProductValidatedEvent event) {
        // In Inventory context - check stock
        InventoryProductId inventoryId = inventoryAdapter.translateToInventory(event.getSalesProductId());

        if (inventoryService.hasSufficientStock(inventoryId, event.getQuantity())) {
            eventPublisher.publishEvent(new InventoryAvailableEvent(event));
        } else {
            eventPublisher.publishEvent(new InventoryInsufficientEvent(event));
        }
    }
}
```

## Migration Strategy

### Phase 1: **Identity Separation** (Week 1-2)
1. **Create Context-Specific ID Types**
   ```java
   // New identity types
   public class SalesProductId extends EntityId { /* Sales-specific */ }
   public class MarketingProductId extends EntityId { /* Marketing-specific */ }
   public class InventoryProductId extends EntityId { /* Inventory-specific */ }
   public class ShippingProductId extends EntityId { /* Shipping-specific */ }
   ```

2. **Create Correlation Infrastructure**
   ```java
   // Correlation table and repository
   @Entity
   public class ProductIdentityCorrelation { /* Mapping table */ }
   ```

### Phase 2: **Database Schema Updates** (Week 3-4)
1. **Add Correlation Columns**
   ```sql
   ALTER TABLE sales.cart_items ADD COLUMN correlation_id VARCHAR(50);
   ALTER TABLE marketing.products ADD COLUMN correlation_id VARCHAR(50);
   -- Add to all product-related tables
   ```

2. **Migrate Existing Data**
   ```java
   // Data migration script
   @Component
   public class ProductIdentityMigration {

       public void migrateExistingData() {
           // Create correlation IDs for existing products
           // Update all tables with correlation mappings
       }
   }
   ```

### Phase 3: **Adapter Implementation** (Week 5-6)
1. **Create Translation Adapters**
   ```java
   // Adapters for cross-context translation
   public class SalesToMarketingAdapter { /* Translation logic */ }
   public class MarketingToInventoryAdapter { /* Translation logic */ }
   ```

2. **Update Service Dependencies**
   ```java
   // Services now use their own ID types
   public class MarketingProductService {
       public Optional<MarketingProductDetails> getProduct(MarketingProductId id) { /* ... */ }
   }
   ```

### Phase 4: **Reactor Refactoring** (Week 7-8)
1. **Convert to Event-Driven**
   ```java
   // Replace direct service calls with events
   eventPublisher.publishEvent(new ProductValidationRequested(marketingId));
   ```

2. **Implement Event Handlers**
   ```java
   // Event listeners in each context
   @EventListener
   public void handleProductValidation(ProductValidationRequested event) { /* ... */ }
   ```

## Benefits of Proper Identity Separation

### ✅ **True Bounded Context Isolation**
- Each context can evolve its product identity independently
- Changes in one context don't break others
- Database schemas are truly independent

### ✅ **Scalability**
- Contexts can be deployed and scaled independently
- No shared database constraints
- Independent data models

### ✅ **Maintainability**
- Clear ownership of data models
- Easier testing and debugging
- Reduced coupling complexity

### ✅ **Flexibility**
- Each context can choose its own ID format
- Independent product lifecycle management
- Context-specific business rules

## Summary

You were absolutely right to identify this issue! The current implementation with shared `ProductId` across all contexts is a major DDD violation. Each bounded context should have:

1. **Its own identity types** (`SalesProductId`, `MarketingProductId`, etc.)
2. **Independent database schemas** with context-specific ID formats
3. **Correlation mechanisms** to translate between contexts when needed
4. **Anti-corruption layers** to handle cross-context communication

This is essential for true bounded context isolation and is a fundamental principle of Domain-Driven Design. The Service Composer Framework doesn't solve this - it just moves the coupling to a different layer. You need explicit architectural patterns (correlation tables, adapters, events) to achieve proper separation.

Would you like me to show you how to implement the identity correlation table and adapters for your specific case?</content>
<parameter name="filePath">c:\Users\alseny\Desktop\react projects\all-our-aggregate\Bounded-Context-Identity-Analysis.md