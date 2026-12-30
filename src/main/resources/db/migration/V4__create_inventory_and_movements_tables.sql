ALTER TABLE products
    ADD CONSTRAINT uk_products_company_id_id UNIQUE (company_id, id);

CREATE TABLE inventories (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    product_id UUID NOT NULL,
    quantity INTEGER NOT NULL,

    CONSTRAINT uk_inventories_company_product UNIQUE (company_id, product_id),
    CONSTRAINT fk_inventories_company_product
        FOREIGN KEY (company_id, product_id)
        REFERENCES products (company_id, id),
    CONSTRAINT chk_inventories_quantity_non_negative CHECK (quantity >= 0)
);

CREATE TABLE stock_movements (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    product_id UUID NOT NULL,
    type VARCHAR(20) NOT NULL,
    quantity_change INTEGER NOT NULL,
    resulting_stock INTEGER NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    reason VARCHAR(500),

    CONSTRAINT fk_stock_movements_company_product
        FOREIGN KEY (company_id, product_id)
        REFERENCES products (company_id, id),
    CONSTRAINT chk_stock_movements_type
        CHECK (type IN ('INBOUND', 'OUTBOUND', 'ADJUSTMENT')),
    CONSTRAINT chk_stock_movements_quantity_change
        CHECK (
            (type = 'INBOUND' AND quantity_change > 0)
            OR (type = 'OUTBOUND' AND quantity_change < 0)
            OR (type = 'ADJUSTMENT' AND quantity_change <> 0)
        ),
    CONSTRAINT chk_stock_movements_resulting_stock_non_negative
        CHECK (resulting_stock >= 0)
);

CREATE INDEX idx_stock_movements_company_product_occurred_at
    ON stock_movements (company_id, product_id, occurred_at);
