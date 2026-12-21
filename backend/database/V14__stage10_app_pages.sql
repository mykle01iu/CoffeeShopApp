-- Stage 10 follow-up; V13 is not modified after application.
CREATE TABLE IF NOT EXISTS app_config (
    id INT NOT NULL PRIMARY KEY,
    store_name VARCHAR(200),
    hotline VARCHAR(50),
    email VARCHAR(150),
    website VARCHAR(500),
    facebook VARCHAR(500),
    address VARCHAR(500),
    opening_hours VARCHAR(200),
    shipping_fee DECIMAL(15,2) NOT NULL DEFAULT 15000.00,
    free_shipping_threshold DECIMAL(15,2) NOT NULL DEFAULT 99000.00,
    loyalty_policy TEXT,
    minimum_app_version VARCHAR(30),
    maintenance_message TEXT,
    updated_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS pages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    slug VARCHAR(200) NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    review_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uq_pages_slug UNIQUE (slug)
);
