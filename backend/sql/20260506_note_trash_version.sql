USE xueji_db;

SET @has_delete_time_column := (
    SELECT COUNT(1)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'note_info'
      AND column_name = 'delete_time'
);

SET @add_delete_time_column_sql := IF(
    @has_delete_time_column = 0,
    'ALTER TABLE note_info ADD COLUMN delete_time DATETIME DEFAULT NULL AFTER deleted',
    'SELECT 1'
);

PREPARE add_delete_time_column_stmt FROM @add_delete_time_column_sql;
EXECUTE add_delete_time_column_stmt;
DEALLOCATE PREPARE add_delete_time_column_stmt;

CREATE TABLE IF NOT EXISTS note_version (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    note_id     BIGINT NOT NULL                    COMMENT '笔记ID',
    user_id     BIGINT NOT NULL                    COMMENT '所属用户ID',
    title       VARCHAR(200) NOT NULL              COMMENT '快照标题',
    content     LONGTEXT                           COMMENT '快照正文',
    category_id BIGINT DEFAULT 0                   COMMENT '快照分类ID',
    cover       VARCHAR(255)                       COMMENT '快照封面',
    status      TINYINT DEFAULT 1                  COMMENT '快照状态',
    is_top      TINYINT DEFAULT 0                  COMMENT '快照置顶',
    is_starred  TINYINT DEFAULT 0                  COMMENT '快照收藏',
    word_count  INT DEFAULT 0                      COMMENT '快照字数',
    summary     VARCHAR(500)                       COMMENT '快照摘要',
    version_no  INT NOT NULL                       COMMENT '版本号',
    change_type VARCHAR(30) NOT NULL               COMMENT '变更类型',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_note_version_note (user_id, note_id, version_no),
    UNIQUE KEY uk_note_version_no (note_id, version_no)
) COMMENT '笔记历史版本表';
