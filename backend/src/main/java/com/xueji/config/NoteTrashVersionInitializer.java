package com.xueji.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NoteTrashVersionInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        try {
            ensureDeleteTimeColumn();
            ensureNoteVersionTable();
        } catch (Exception exception) {
            log.warn("初始化回收站/历史版本表结构失败，请手动执行 backend/sql/20260506_note_trash_version.sql", exception);
        }
    }

    private void ensureDeleteTimeColumn() {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(1)
                FROM information_schema.columns
                WHERE table_schema = DATABASE()
                  AND table_name = 'note_info'
                  AND column_name = 'delete_time'
                """, Integer.class);
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE note_info ADD COLUMN delete_time DATETIME DEFAULT NULL AFTER deleted");
        log.info("已自动补充 note_info.delete_time 字段");
    }

    private void ensureNoteVersionTable() {
        jdbcTemplate.execute("""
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
                ) COMMENT '笔记历史版本表'
                """);
    }
}
