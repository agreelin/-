USE xueji_db;

ALTER TABLE sys_user
    MODIFY email VARCHAR(100) NULL COMMENT '邮箱';

SET @has_email_unique_index := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_user'
      AND index_name = 'uk_sys_user_email'
);

SET @add_email_unique_index_sql := IF(
    @has_email_unique_index = 0,
    'ALTER TABLE sys_user ADD UNIQUE KEY uk_sys_user_email (email)',
    'SELECT 1'
);

PREPARE add_email_unique_index_stmt FROM @add_email_unique_index_sql;
EXECUTE add_email_unique_index_stmt;
DEALLOCATE PREPARE add_email_unique_index_stmt;

CREATE TABLE IF NOT EXISTS email_verification_code (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    email       VARCHAR(100) NOT NULL                 COMMENT '邮箱',
    code        VARCHAR(10) NOT NULL                  COMMENT '验证码',
    scene       VARCHAR(30) NOT NULL                  COMMENT '使用场景，如 REGISTER',
    used        TINYINT DEFAULT 0                     COMMENT '是否已使用',
    send_ip     VARCHAR(64)                           COMMENT '发送请求IP',
    expire_time DATETIME NOT NULL                     COMMENT '过期时间',
    verify_time DATETIME DEFAULT NULL                 COMMENT '验证时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_email_scene_create_time (email, scene, create_time),
    INDEX idx_email_scene_code (email, scene, code)
) COMMENT '邮箱验证码表';
