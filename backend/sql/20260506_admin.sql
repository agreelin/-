USE xueji_db;

SET @has_role_column := (
    SELECT COUNT(1)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_user'
      AND column_name = 'role'
);

SET @add_role_column_sql := IF(
    @has_role_column = 0,
    'ALTER TABLE sys_user ADD COLUMN role VARCHAR(20) DEFAULT ''USER'' COMMENT ''角色：USER/ADMIN'' AFTER status',
    'SELECT 1'
);

PREPARE add_role_column_stmt FROM @add_role_column_sql;
EXECUTE add_role_column_stmt;
DEALLOCATE PREPARE add_role_column_stmt;

UPDATE sys_user SET role = 'USER' WHERE role IS NULL OR role = '';

INSERT INTO sys_user (username, password, nickname, email, ai_shortcut, status, role)
SELECT 'admin', '$2a$10$lI1lz91BXL3KvdL5IuvneO6k8UbDMN8rW4Ybhak8lEcNzmd56Po86', 'Admin', 'admin@xueji.local', 'Ctrl+Space', 1, 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'admin');

CREATE TABLE IF NOT EXISTS admin_backup_record (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    admin_user_id BIGINT NOT NULL                    COMMENT '管理员用户ID',
    backup_type   VARCHAR(50) NOT NULL               COMMENT '备份类型',
    file_name     VARCHAR(255) NOT NULL              COMMENT '文件名',
    file_path     VARCHAR(500) NOT NULL              COMMENT '文件路径',
    file_size     BIGINT DEFAULT 0                   COMMENT '文件大小',
    status        VARCHAR(30) DEFAULT 'SUCCESS'       COMMENT '状态',
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP
) COMMENT '管理员备份记录表';
