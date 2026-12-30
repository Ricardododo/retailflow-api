ALTER TABLE categories
    ADD CONSTRAINT uk_categories_company_id_id UNIQUE (company_id, id);

ALTER TABLE products
    ADD COLUMN category_id UUID;

ALTER TABLE products
    ADD CONSTRAINT fk_products_company_category
        FOREIGN KEY (company_id, category_id)
        REFERENCES categories (company_id, id);
