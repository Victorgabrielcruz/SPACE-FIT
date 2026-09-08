CREATE TABLE catalog.product_tag (
    product_id UUID NOT NULL,
    tag VARCHAR(50) NOT NULL,
    CONSTRAINT pk_product_tag PRIMARY KEY (product_id, tag),
    CONSTRAINT fk_product_tag_product FOREIGN KEY (product_id)
        REFERENCES catalog.product (id) ON DELETE CASCADE
);

CREATE INDEX idx_product_tag_search ON catalog.product_tag (LOWER(tag));
