-- Seed baseline product data for local development
-- Using H2-compatible syntax for conditional inserts

-- Marketing: product details (ID used across bounded contexts)
INSERT INTO product_details (product_id, name, description, image_url, category, brand, short_description, specifications, features, is_active, is_featured, view_count, rating, review_count, tags, meta_title, meta_description, meta_keywords, created_at, updated_at) VALUES (
    '123',
    'Sample Product 123',
    'Demo product used for initial seeding so add-to-cart works out of the box.',
    NULL,
    'Demo',
    'Acme',
    'A seeded demo product',
    NULL,
    NULL,
    TRUE,
    FALSE,
    0,
    4.5,
    0,
    'demo,seed',
    'Sample Product 123',
    'Demo product 123 for local testing',
    'demo,seed,123',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- Sales: product price (embedded Money -> amount + currency columns)
INSERT INTO product_prices (id, product_id, price_amount, price_currency, is_active, created_at, updated_at) VALUES (
    1001, 123, 19.99, 'USD', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
);

-- Inventory: stock item with initial inventory
INSERT INTO stock_items (product_id, inventory, reserved_quantity, minimum_stock_level, restock_threshold, last_updated) VALUES (
    '123', 100, 0, 5, 10, CURRENT_TIMESTAMP
);
