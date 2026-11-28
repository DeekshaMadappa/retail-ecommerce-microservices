CREATE TABLE inventory (
    product_id BIGINT PRIMARY KEY CHECK (product_id > 0),
    quantity INTEGER NOT NULL CHECK (quantity >= 0)
);
