# Ecommerce API JSON Examples

This directory contains JSON request and response examples for the Service Composer Framework ecommerce application.

## API Endpoints

### 1. Add Item to Cart
**Endpoint:** `POST /cart/{cartId}/add`

**Purpose:** Add a product to the shopping cart with validation across all bounded contexts (Sales, Marketing, Inventory, Shipping).

**Request Parameters:**
- `cartId` (path parameter): The cart identifier
- `productId` (query parameter): Sales context product ID (format: "SALES-{number}")
- `quantity` (query parameter): Quantity to add

**Example Request:**
```bash
POST /cart/cart-123/add?productId=SALES-123&quantity=2
```

**Testing Scenarios:**

#### Success Case - Product Available
```bash
# Add 2 units of product SALES-123 to cart cart-123
POST /cart/cart-123/add?productId=SALES-123&quantity=2
```

**Response:**
```json
{
  "cartOperationState": "ITEM_ADDED",
  "cartSummary": {
    "correlationId": "CART-cart-123-1727720000000",
    "totalAmount": 59.98,
    "shippingCost": 9.99,
    "currency": "USD",
    "quantity": 2
  }
}
```

#### Error Case - Product Not Found
```bash
POST /cart/cart-123/add?productId=SALES-999&quantity=1
```

**Response:**
```json
{
  "cartOperationState": "FAILED",
  "error": "No correlation found for Sales product ID: SALES-999"
}
```

#### Error Case - Insufficient Inventory
```bash
POST /cart/cart-123/add?productId=SALES-456&quantity=1000
```

**Response:**
```json
{
  "cartOperationState": "FAILED",
  "error": "Insufficient inventory for product: SALES-456"
}
```

#### Error Case - Invalid Product ID Format
```bash
POST /cart/cart-123/add?productId=INVALID-123&quantity=1
```

**Response:**
```json
{
  "cartOperationState": "FAILED",
  "error": "Invalid product ID format: INVALID-123"
}
```

**cURL Examples:**

```bash
# Success case
curl -X POST "http://localhost:8080/cart/cart-123/add?productId=SALES-123&quantity=2"

# Product not found
curl -X POST "http://localhost:8080/cart/cart-123/add?productId=SALES-999&quantity=1"

# Insufficient inventory
curl -X POST "http://localhost:8080/cart/cart-123/add?productId=SALES-456&quantity=1000"
```

**Postman Collection Examples:**
{
  "info": {
    "name": "DDD Refactored Ecommerce API",
    "description": "Test the new bounded context isolated add-to-cart functionality"
  },
  "item": [
    {
      "name": "Add Item to Cart - Success",
      "request": {
        "method": "POST",
        "header": [
          {
            "key": "Content-Type",
            "value": "application/x-www-form-urlencoded"
          }
        ],
        "url": {
          "raw": "{{baseUrl}}/cart/cart-123/add?productId=SALES-123&quantity=2",
          "host": ["{{baseUrl}}"],
          "path": ["cart", "cart-123", "add"],
          "query": [
            {
              "key": "productId",
              "value": "SALES-123"
            },
            {
              "key": "quantity",
              "value": "2"
            }
          ]
        }
      }
    },
    {
      "name": "Add Item to Cart - Product Not Found",
      "request": {
        "method": "POST",
        "header": [
          {
            "key": "Content-Type",
            "value": "application/x-www-form-urlencoded"
          }
        ],
        "url": {
          "raw": "{{baseUrl}}/cart/cart-123/add?productId=SALES-999&quantity=1",
          "host": ["{{baseUrl}}"],
          "path": ["cart", "cart-123", "add"],
          "query": [
            {
              "key": "productId",
              "value": "SALES-999"
            },
            {
              "key": "quantity",
              "value": "1"
            }
          ]
        }
      }
    },
    {
      "name": "Add Item to Cart - Insufficient Inventory",
      "request": {
        "method": "POST",
        "header": [
          {
            "key": "Content-Type",
            "value": "application/x-www-form-urlencoded"
          }
        ],
        "url": {
          "raw": "{{baseUrl}}/cart/cart-123/add?productId=SALES-456&quantity=1000",
          "host": ["{{baseUrl}}"],
          "path": ["cart", "cart-123", "add"],
          "query": [
            {
              "key": "productId",
              "value": "SALES-456"
            },
            {
              "key": "quantity",
              "value": "1000"
            }
          ]
        }
      }
    }
  ],
  "variable": [
    {
      "key": "baseUrl",
      "value": "http://localhost:8080"
    }
  ]
}
```

### 2. Get Shopping Cart
**Endpoint:** `GET /cart/{id}`

**Purpose:** Retrieve detailed cart information including items, pricing, inventory status, shipping options, and marketing promotions.

**Example Response:** See `cart-response.json`

**Error Response:** See `cart-error-response.json`

### 2. Create Purchase Order
**Endpoint:** `POST /purchases`

**Purpose:** Process a complete purchase including validation, inventory commitment, payment processing, and order completion.

**Example Request:** See `purchase-request.json`

**Example Response:** See `purchase-response.json`

**Error Responses:**
- Validation errors: `purchase-validation-error.json`
- Payment failures: `purchase-payment-error.json`

## Request/Response Structure

### Cart Response Structure
```json
{
  "cart": {
    "id": "string",
    "items": [
      {
        "id": "string",
        "productId": "string",
        "productName": "string",
        "quantity": "number",
        "unitPrice": "number",
        "totalPrice": "number",
        "imageUrl": "string",
        "availableStock": "number",
        "isAvailable": "boolean",
        "isLowStock": "boolean",
        "availabilityMessage": "string"
      }
    ],
    "totalAmount": "number",
    "currency": "string",
    "itemCount": "number",
    "hasUnavailableItems": "boolean",
    "hasLowStockItems": "boolean",
    "canCheckout": "boolean",
    "shippingOptions": [...],
    "marketingPromotions": [...]
  }
}
```

### Purchase Request Structure
```json
{
  "cartId": "string",
  "customerInfo": {
    "email": "string",
    "firstName": "string",
    "lastName": "string",
    "phone": "string"
  },
  "shippingAddress": {...},
  "billingAddress": {...},
  "paymentMethod": "CREDIT_CARD|DEBIT_CARD|PAYPAL",
  "cardDetails": {...},
  "shippingOption": "string",
  "promoCode": "string",
  "notes": "string"
}
```

### Purchase Response Structure
```json
{
  "orderId": "string",
  "status": "COMPLETED|FAILED",
  "orderSummary": {...},
  "payment": {...},
  "shipping": {...},
  "items": [...],
  "customerInfo": {...},
  "appliedPromotions": [...],
  "timeline": [...]
}
```

## Error Handling

All error responses follow a consistent structure:

```json
{
  "error": "string",
  "errorCode": "string",
  "message": "string",
  "timestamp": "ISO-8601 datetime",
  // Additional error-specific fields...
}
```

## Testing

Use these JSON files to:
1. Test API endpoints with tools like Postman or curl
2. Validate response structures in integration tests
3. Document API contracts for frontend development
4. Create mock responses for frontend development

## Testing Prerequisites

### Database Setup
Before testing the add-to-cart endpoint, ensure the correlation data is populated:

```sql
-- The schema-correlation.sql file creates and populates the correlation table
-- Sample data for testing:
INSERT INTO product_identity_correlation (correlation_id, sales_product_id, marketing_product_id, inventory_product_id, shipping_product_id)
VALUES
    ('CORR-001', 'SALES-123', 'MKT-123', 'INV-123', 'SHIP-123'),
    ('CORR-002', 'SALES-456', 'MKT-456', 'INV-456', 'SHIP-456')
ON DUPLICATE KEY UPDATE
    sales_product_id = VALUES(sales_product_id),
    marketing_product_id = VALUES(marketing_product_id),
    inventory_product_id = VALUES(inventory_product_id),
    shipping_product_id = VALUES(shipping_product_id);
```

### Application Configuration
Ensure virtual threads are enabled in `application.yml`:
```yaml
spring:
  threads:
    virtual:
      enabled: true
```

### Test Product IDs
- **SALES-123**: Valid product with full correlation (use for success tests)
- **SALES-456**: Valid product with low inventory (use for insufficient stock tests)
- **SALES-999**: Non-existent product (use for not found tests)
- **INVALID-123**: Invalid format (use for validation tests)

## Service Composer Framework

This ecommerce application uses bounded contexts with the new DDD architecture:
- **Sales**: Cart management, product pricing (uses `SalesProductId`)
- **Marketing**: Promotions, discounts (uses `MarketingProductId`)
- **Inventory**: Stock levels, availability (uses `InventoryProductId`)
- **Shipping**: Delivery options, tracking (uses `ShippingProductId`)
- **Correlation**: Identity mapping between contexts via `ProductIdentityCorrelation`

The add-to-cart process now uses **event-driven orchestration** instead of direct service calls, providing true bounded context isolation.