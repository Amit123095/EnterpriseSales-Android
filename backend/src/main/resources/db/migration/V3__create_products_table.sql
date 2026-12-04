
CREATE TABLE products (
    id UUID PRIMARY KEY,

    product_code VARCHAR(50) NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    description TEXT,
    category VARCHAR(100) NOT NULL,

    unit_price NUMERIC(12, 2) NOT NULL,
    tax_rate NUMERIC(5, 2) NOT NULL DEFAULT 0.00,

    stock_quantity INTEGER NOT NULL DEFAULT 0,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_products_product_code UNIQUE (product_code),

    CONSTRAINT chk_products_unit_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_products_tax_rate
        CHECK (tax_rate >= 0 AND tax_rate <= 100),

    CONSTRAINT chk_products_stock_quantity
        CHECK (stock_quantity >= 0)
);

CREATE INDEX idx_products_product_name
    ON products (LOWER(product_name));

CREATE INDEX idx_products_category
    ON products (category);

CREATE INDEX idx_products_is_active
    ON products (is_active);
