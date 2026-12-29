CREATE TABLE categories (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL,

    CONSTRAINT uk_categories_company_name UNIQUE (company_id, name),
    CONSTRAINT chk_categories_name_not_blank CHECK (TRIM(name) <> '')
);
