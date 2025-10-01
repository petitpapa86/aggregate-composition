-- Database migration script for Product Identity Correlation
-- This script creates the correlation table and populates it with sample data

-- Create the product_identity_correlation table
CREATE TABLE IF NOT EXISTS product_identity_correlation (
    correlation_id VARCHAR(255) PRIMARY KEY,
    sales_product_id VARCHAR(255),
    marketing_product_id VARCHAR(255),
    inventory_product_id VARCHAR(255),
    shipping_product_id VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Create indexes for efficient lookups
CREATE INDEX IF NOT EXISTS idx_sales_product_id ON product_identity_correlation(sales_product_id);
CREATE INDEX IF NOT EXISTS idx_marketing_product_id ON product_identity_correlation(marketing_product_id);
CREATE INDEX IF NOT EXISTS idx_inventory_product_id ON product_identity_correlation(inventory_product_id);
CREATE INDEX IF NOT EXISTS idx_shipping_product_id ON product_identity_correlation(shipping_product_id);

-- Insert sample correlation data
-- Assuming we have products with IDs 1, 2, 3
INSERT INTO product_identity_correlation (correlation_id, sales_product_id, marketing_product_id, inventory_product_id, shipping_product_id)
VALUES
    ('CORR-001', 'SALES-1', 'MKT-1', 'INV-1', 'SHIP-1'),
    ('CORR-002', 'SALES-2', 'MKT-2', 'INV-2', 'SHIP-2'),
    ('CORR-003', 'SALES-3', 'MKT-3', 'INV-3', 'SHIP-3')
ON DUPLICATE KEY UPDATE
    sales_product_id = VALUES(sales_product_id),
    marketing_product_id = VALUES(marketing_product_id),
    inventory_product_id = VALUES(inventory_product_id),
    shipping_product_id = VALUES(shipping_product_id),
    updated_at = CURRENT_TIMESTAMP;