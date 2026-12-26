CREATE TABLE products (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    sku VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    price NUMERIC(19, 2) NOT NULL,
    active BOOLEAN NOT NULL,

    CONSTRAINT uk_products_company_sku UNIQUE (company_id, sku),
    CONSTRAINT chk_products_price_non_negative CHECK (price >= 0),
    CONSTRAINT chk_products_sku_not_blank CHECK (TRIM(sku) <> ''),
    CONSTRAINT chk_products_name_not_blank CHECK (TRIM(name) <> '')
);