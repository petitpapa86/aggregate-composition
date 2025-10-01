# API Testing Examples with curl

## Get Shopping Cart
```bash
curl -X GET "http://localhost:8080/cart/cart-123" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json"
```

## Create Purchase Order
```bash
curl -X POST "http://localhost:8080/purchases" \
  -H "Content-Type: application/json" \
  -H "Accept: application/json" \
  -d @purchase-request.json
```

## Error Scenarios

### Invalid Cart ID
```bash
curl -X GET "http://localhost:8080/cart/invalid-cart-id" \
  -H "Content-Type: application/json"
```

### Purchase with Invalid Payment
```bash
curl -X POST "http://localhost:8080/purchases" \
  -H "Content-Type: application/json" \
  -d '{
    "cartId": "cart-123",
    "paymentMethod": "CREDIT_CARD",
    "cardDetails": {
      "cardNumber": "invalid",
      "expiryMonth": "13",
      "expiryYear": "2020"
    }
  }'
```

## Using JSON Files

### Test with sample data
```bash
# Get cart
curl -X GET "http://localhost:8080/cart/cart-123" > response.json

# Create purchase
curl -X POST "http://localhost:8080/purchases" \
  -H "Content-Type: application/json" \
  -d @purchase-request.json > purchase-response.json
```

### Validate JSON structure
```bash
# Pretty print JSON response
curl -X GET "http://localhost:8080/cart/cart-123" | jq '.'

# Validate against schema (if you have jq)
curl -X GET "http://localhost:8080/cart/cart-123" | jq '.cart.id'
```

## Postman Collection

Import these curl commands into Postman or create a collection with:
- GET Cart request
- POST Purchase request
- Error scenario requests

Set environment variables:
- `base_url`: `http://localhost:8080`
- `cart_id`: `cart-123`