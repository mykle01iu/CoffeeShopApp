CREATE TABLE security_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    event VARCHAR(50) NOT NULL,
    detail VARCHAR(500) NULL,
    created_at DATETIME NOT NULL
);
