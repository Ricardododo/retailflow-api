CREATE TABLE customers (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(255),

    CONSTRAINT chk_customers_name_not_blank
        CHECK (TRIM(name) <> ''),
    CONSTRAINT chk_customers_email_not_blank
        CHECK (TRIM(email) <> ''),
    CONSTRAINT chk_customers_email_format
        CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+[.][^@[:space:]]+$'),
    CONSTRAINT chk_customers_phone_not_blank
        CHECK (phone IS NULL OR TRIM(phone) <> '')
);
