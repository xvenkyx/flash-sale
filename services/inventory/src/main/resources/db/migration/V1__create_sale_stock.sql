-- V1: the durable record of each flash sale's stock.
-- Redis holds the live counter during the sale (fast); this table is the source of truth
-- for what was actually SOLD (confirmed after payment).

CREATE TABLE sale_stock (
    sale_id             UUID        PRIMARY KEY,           -- same id as the catalog's flash sale
    total_stock         INTEGER     NOT NULL CHECK (total_stock > 0),
    per_customer_limit  INTEGER     NOT NULL CHECK (per_customer_limit > 0),
    sold                INTEGER     NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ NOT NULL,
    updated_at          TIMESTAMPTZ NOT NULL,
    version             BIGINT      NOT NULL,              -- optimistic locking (@Version)

    -- Last line of defence against overselling: even if every other check had a bug,
    -- the database itself refuses to record more sold units than exist.
    CONSTRAINT sale_stock_sold_within_total CHECK (sold >= 0 AND sold <= total_stock)
);
