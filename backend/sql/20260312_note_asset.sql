CREATE TABLE IF NOT EXISTS note_asset (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  note_id BIGINT NULL,
  asset_type VARCHAR(20) NOT NULL,
  origin_name VARCHAR(255) NULL,
  mime_type VARCHAR(120) NULL,
  file_ext VARCHAR(20) NULL,
  file_size BIGINT NULL,
  file_path VARCHAR(500) NOT NULL,
  access_url VARCHAR(500) NOT NULL,
  sha256 VARCHAR(128) NULL,
  storage_type VARCHAR(20) NOT NULL DEFAULT 'local',
  deleted TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NULL,
  update_time DATETIME NULL,
  INDEX idx_user_note (user_id, note_id),
  INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

