CREATE TABLE banners (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(150) NOT NULL, image_url VARCHAR(500) NOT NULL,
 link_type VARCHAR(30), link_target VARCHAR(500), start_at DATETIME NULL, end_at DATETIME NULL,
 sort_order INT NOT NULL DEFAULT 0, available BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL
);
CREATE INDEX idx_banners_active ON banners(available,start_at,end_at,sort_order);

CREATE TABLE popups (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(150) NOT NULL, image_url VARCHAR(500) NOT NULL,
 description TEXT NULL, button_text VARCHAR(50), link_type VARCHAR(30), link_target VARCHAR(500),
 start_at DATETIME NULL, end_at DATETIME NULL, priority INT NOT NULL DEFAULT 0,
 display_frequency VARCHAR(30), available BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL
);
CREATE INDEX idx_popups_active ON popups(available,start_at,end_at,priority);

CREATE TABLE posts (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, slug VARCHAR(200) NOT NULL, title VARCHAR(200) NOT NULL,
 summary VARCHAR(500), content TEXT NOT NULL, image_url VARCHAR(500), type VARCHAR(20) NOT NULL,
 published_at DATETIME NULL, available BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 CONSTRAINT uq_posts_slug UNIQUE(slug)
);

CREATE TABLE notifications (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NULL, title VARCHAR(150) NOT NULL,
 body VARCHAR(1000) NOT NULL, type VARCHAR(30) NOT NULL, reference_type VARCHAR(30),
 reference_id VARCHAR(100), created_at DATETIME NOT NULL,
 CONSTRAINT fk_notifications_user FOREIGN KEY(user_id) REFERENCES users(id)
);
CREATE INDEX idx_notifications_user_created ON notifications(user_id,created_at);

CREATE TABLE notification_reads (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, notification_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
 read_at DATETIME NOT NULL,
 CONSTRAINT uq_notification_user UNIQUE(notification_id,user_id),
 CONSTRAINT fk_notification_reads_notification FOREIGN KEY(notification_id) REFERENCES notifications(id),
 CONSTRAINT fk_notification_reads_user FOREIGN KEY(user_id) REFERENCES users(id)
);

CREATE TABLE user_devices (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, fcm_token VARCHAR(500) NOT NULL,
 platform VARCHAR(20) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 CONSTRAINT fk_user_devices_user FOREIGN KEY(user_id) REFERENCES users(id)
);
