CREATE TABLE inventory_reservation (
    reservation_id UUID PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES inventory(product_id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    released BOOLEAN NOT NULL DEFAULT FALSE
);
