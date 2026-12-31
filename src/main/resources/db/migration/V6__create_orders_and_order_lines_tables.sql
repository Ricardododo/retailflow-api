ALTER TABLE customers
    ADD CONSTRAINT uk_customers_company_id_id UNIQUE (company_id, id);

CREATE TABLE orders (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    total_amount NUMERIC(19, 2) NOT NULL,

    CONSTRAINT uk_orders_company_id_id UNIQUE (company_id, id),
    CONSTRAINT fk_orders_company_customer
        FOREIGN KEY (company_id, customer_id)
        REFERENCES customers (company_id, id),
    CONSTRAINT chk_orders_total_amount_non_negative CHECK (total_amount >= 0)
);

CREATE TABLE order_lines (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    company_id UUID NOT NULL,
    product_id UUID NOT NULL,
    line_index INTEGER NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    line_amount NUMERIC(19, 2) NOT NULL,

    CONSTRAINT uk_order_lines_company_order_line_index
        UNIQUE (company_id, order_id, line_index),
    CONSTRAINT fk_order_lines_company_order
        FOREIGN KEY (company_id, order_id)
        REFERENCES orders (company_id, id),
    CONSTRAINT fk_order_lines_company_product
        FOREIGN KEY (company_id, product_id)
        REFERENCES products (company_id, id),
    CONSTRAINT chk_order_lines_line_index_non_negative CHECK (line_index >= 0),
    CONSTRAINT chk_order_lines_quantity_positive CHECK (quantity > 0),
    CONSTRAINT chk_order_lines_unit_price_non_negative CHECK (unit_price >= 0),
    CONSTRAINT chk_order_lines_line_amount_non_negative CHECK (line_amount >= 0)
);

CREATE INDEX idx_orders_company_id
    ON orders (company_id);

CREATE INDEX idx_order_lines_order_id
    ON order_lines (order_id);
