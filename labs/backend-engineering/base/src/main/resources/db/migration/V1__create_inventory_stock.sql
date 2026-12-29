CREATE TABLE inventory_stock (
    sku text PRIMARY KEY,
    available integer NOT NULL CHECK (available >= 0)
);
