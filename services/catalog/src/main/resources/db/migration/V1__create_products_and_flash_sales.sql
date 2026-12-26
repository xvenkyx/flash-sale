-- V1: first version of the catalog schema.
-- Flyway runs this once and records it in flyway_schema_history.
-- Never edit this file after it is merged: add V2__..., V3__... instead.

CREATE TABLE products (
    id            UUID          PRIMARY KEY,
    sku           VARCHAR(64)   NOT NULL UNIQUE,
    name          VARCHAR(200)  NOT NULL,
    description   TEXT,
    price_amount  NUMERIC(19,4) NOT NULL CHECK (price_amount >= 0),
    currency      VARCHAR(3)    NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL,
    version       BIGINT        NOT NULL
);

CREATE TABLE flash_sales (
    id                  UUID          PRIMARY KEY,
    product_id          UUID          NOT NULL REFERENCES products (id),
    sale_price_amount   NUMERIC(19,4) NOT NULL CHECK (sale_price_amount >= 0),
    currency            VARCHAR(3)    NOT NULL,
    starts_at           TIMESTAMPTZ   NOT NULL,
    ends_at             TIMESTAMPTZ   NOT NULL,
    total_stock         INTEGER       NOT NULL CHECK (total_stock > 0),
    per_customer_limit  INTEGER       NOT NULL CHECK (per_customer_limit > 0),
    created_at          TIMESTAMPTZ   NOT NULL,
    updated_at          TIMESTAMPTZ   NOT NULL,
    version             BIGINT        NOT NULL,
    CONSTRAINT flash_sales_window_valid CHECK (ends_at > starts_at)
);

-- "Which sales are live right now?" is the hottest query, so index the time window.
CREATE INDEX idx_flash_sales_window ON flash_sales (starts_at, ends_at);
CREATE INDEX idx_flash_sales_product ON flash_sales (product_id);
