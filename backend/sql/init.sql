CREATE DATABASE IF NOT EXISTS xueji_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE xueji_db;

-- 1. 用户表
CREATE TABLE sys_user (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    username        VARCHAR(50) NOT NULL UNIQUE        COMMENT '登录用户名',
    password        VARCHAR(255) NOT NULL              COMMENT 'BCrypt加密密码',
    nickname        VARCHAR(50)                        COMMENT '昵称',
    email           VARCHAR(100) NOT NULL UNIQUE        COMMENT '邮箱',
    avatar          VARCHAR(255)                       COMMENT '头像URL',
    ai_shortcut     VARCHAR(30)  DEFAULT 'Ctrl+Space'  COMMENT '调用AI的快捷键标识（前端用）',
    active_provider_id BIGINT DEFAULT NULL             COMMENT '当前激活的AI提供商配置ID（关联 ai_provider_config.id）',
    status          TINYINT DEFAULT 1                  COMMENT '1正常 0禁用',
    role            VARCHAR(20) DEFAULT 'USER'         COMMENT '角色：USER/ADMIN',
    deleted         TINYINT DEFAULT 0,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '用户表';

INSERT INTO sys_user (username, password, nickname, email, ai_shortcut, status, role) VALUES
('admin', '$2a$10$lI1lz91BXL3KvdL5IuvneO6k8UbDMN8rW4Ybhak8lEcNzmd56Po86', 'Admin', 'admin@xueji.local', 'Ctrl+Space', 1, 'ADMIN');

-- 1.0.1 邮箱验证码表
CREATE TABLE email_verification_code (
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

-- 1.0.2 管理员备份记录表
CREATE TABLE admin_backup_record (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    admin_user_id BIGINT NOT NULL                    COMMENT '管理员用户ID',
    backup_type   VARCHAR(50) NOT NULL               COMMENT '备份类型',
    file_name     VARCHAR(255) NOT NULL              COMMENT '文件名',
    file_path     VARCHAR(500) NOT NULL              COMMENT '文件路径',
    file_size     BIGINT DEFAULT 0                   COMMENT '文件大小',
    status        VARCHAR(30) DEFAULT 'SUCCESS'       COMMENT '状态',
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP
) COMMENT '管理员备份记录表';

-- 1.1 AI提供商预设模板表（系统级，全局共享，不与用户绑定）
CREATE TABLE ai_provider_template (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    name         VARCHAR(50) NOT NULL               COMMENT '提供商名称，如 DeepSeek、Gemini、OpenAI、Claude',
    slug         VARCHAR(30) NOT NULL UNIQUE         COMMENT '唯一标识，如 deepseek/gemini/openai/claude',
    base_url     VARCHAR(255) NOT NULL               COMMENT '默认API基础地址',
    models       JSON                                COMMENT '该提供商支持的常用模型列表，JSON数组，如 ["deepseek-chat","deepseek-reasoner"]',
    default_model VARCHAR(100)                       COMMENT '默认推荐模型',
    auth_header  VARCHAR(50) DEFAULT 'Authorization' COMMENT '鉴权请求头名称',
    auth_prefix  VARCHAR(20) DEFAULT 'Bearer'        COMMENT '鉴权前缀，如 Bearer',
    api_doc_url  VARCHAR(255)                        COMMENT '官方文档链接',
    logo_url     VARCHAR(255)                        COMMENT '提供商Logo图标URL',
    sort_order   INT DEFAULT 0                       COMMENT '前端展示排序',
    is_active    TINYINT DEFAULT 1                   COMMENT '是否启用此模板',
    create_time  DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT 'AI提供商预设模板表（系统级）';

-- 预置四大提供商模板初始数据
INSERT INTO ai_provider_template (name, slug, base_url, models, default_model, api_doc_url, sort_order) VALUES
(
    'DeepSeek',
    'deepseek',
    'https://api.deepseek.com/v1',
    '["deepseek-chat","deepseek-reasoner"]',
    'deepseek-chat',
    'https://platform.deepseek.com/api-docs/',
    1
),
(
    'Gemini',
    'gemini',
    'https://generativelanguage.googleapis.com/v1beta/openai',
    '["gemini-2.0-flash","gemini-2.0-flash-thinking-exp","gemini-1.5-pro","gemini-1.5-flash"]',
    'gemini-2.0-flash',
    'https://ai.google.dev/gemini-api/docs',
    2
),
(
    'OpenAI',
    'openai',
    'https://api.openai.com/v1',
    '["gpt-4o","gpt-4o-mini","gpt-4-turbo","gpt-3.5-turbo"]',
    'gpt-4o-mini',
    'https://platform.openai.com/docs',
    3
),
(
    'Claude',
    'claude',
    'https://api.anthropic.com/v1',
    '["claude-opus-4-5","claude-sonnet-4-5","claude-haiku-4-5"]',
    'claude-sonnet-4-5',
    'https://docs.anthropic.com/en/api/getting-started',
    4
);

-- 1.2 用户AI提供商配置表（用户级，每个用户可配置多个提供商）
CREATE TABLE ai_provider_config (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id      BIGINT NOT NULL                    COMMENT '所属用户ID',
    template_id  BIGINT DEFAULT NULL                COMMENT '关联的模板ID（NULL表示自定义提供商）',
    alias        VARCHAR(50)                        COMMENT '用户自定义此配置的别名，如"我的DeepSeek"',
    base_url     VARCHAR(255) NOT NULL               COMMENT '实际使用的API基础地址（可覆盖模板默认值）',
    api_key      VARCHAR(500) NOT NULL               COMMENT '用户填写的API Key（本地部署不加密）',
    model        VARCHAR(100) NOT NULL               COMMENT '用户选择使用的具体模型',
    is_default   TINYINT DEFAULT NULL               COMMENT '是否为该用户的默认配置：1默认 NULL非默认（每用户仅一条为1）',
    deleted      TINYINT DEFAULT 0,
    create_time  DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_default (user_id, is_default)
) COMMENT '用户AI提供商配置表（用户级）';

-- 2. 用户登录记录表（用于热力图）
CREATE TABLE user_login_log (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL                    COMMENT '用户ID',
    login_date  DATE NOT NULL                      COMMENT '登录日期',
    login_count INT DEFAULT 1                      COMMENT '当日登录次数',
    UNIQUE KEY uk_user_date (user_id, login_date)
) COMMENT '用户登录热力图记录表';

-- 3. 笔记分类表（支持无限层级树）
CREATE TABLE note_category (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    parent_id   BIGINT DEFAULT 0                   COMMENT '父分类ID，0为根',
    name        VARCHAR(50) NOT NULL,
    icon        VARCHAR(50)                        COMMENT 'emoji或图标名',
    sort_order  INT DEFAULT 0,
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '笔记分类表';

-- 4. 标签表
CREATE TABLE note_tag (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    name        VARCHAR(30) NOT NULL,
    color       VARCHAR(20) DEFAULT '#409EFF',
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_tag (user_id, name)
) COMMENT '标签表';

-- 5. 笔记主表
CREATE TABLE note_info (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id       BIGINT NOT NULL,
    category_id   BIGINT DEFAULT 0,
    title         VARCHAR(200) NOT NULL,
    content       LONGTEXT                         COMMENT 'Markdown原文',
    summary       VARCHAR(500)                     COMMENT '自动摘要（前150字）',
    cover         VARCHAR(255),
    is_top        TINYINT DEFAULT 0                COMMENT '是否置顶',
    is_starred    TINYINT DEFAULT 0                COMMENT '是否收藏',
    view_count    INT DEFAULT 0,
    word_count    INT DEFAULT 0,
    status        TINYINT DEFAULT 1                COMMENT '1正常 0草稿',
    deleted       TINYINT DEFAULT 0,
    delete_time   DATETIME DEFAULT NULL,
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FULLTEXT INDEX ft_note_search (title, content) WITH PARSER ngram
) COMMENT '笔记主表' DEFAULT CHARSET=utf8mb4;

CREATE TABLE note_version (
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

-- 6. 笔记标签关联表
CREATE TABLE note_tag_relation (
    id      BIGINT PRIMARY KEY AUTO_INCREMENT,
    note_id BIGINT NOT NULL,
    tag_id  BIGINT NOT NULL,
    UNIQUE KEY uk_note_tag (note_id, tag_id)
) COMMENT '笔记-标签关联表';

-- 7. 笔记双向链接表（星链/知识图谱核心）
CREATE TABLE note_link (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id        BIGINT NOT NULL,
    source_note_id BIGINT NOT NULL                 COMMENT '源笔记ID',
    target_note_id BIGINT NOT NULL                 COMMENT '目标笔记ID',
    link_text      VARCHAR(200)                    COMMENT '链接锚文本，如[[笔记标题]]',
    link_type      VARCHAR(20) DEFAULT 'REFERENCE' COMMENT 'REFERENCE引用/RELATED相关',
    create_time    DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_link (source_note_id, target_note_id)
) COMMENT '笔记双向链接表';

-- 8. AI对话上下文记录表
CREATE TABLE ai_chat_record (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    note_id     BIGINT                             COMMENT '关联的笔记ID（可为空）',
    role        VARCHAR(20) NOT NULL               COMMENT 'user/assistant/system',
    content     TEXT NOT NULL                      COMMENT '消息内容',
    tokens      INT DEFAULT 0                      COMMENT '消耗token数',
    session_id  VARCHAR(64)                        COMMENT '会话分组ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) COMMENT 'AI对话记录表';

-- 9. 数据备份记录表
CREATE TABLE backup_record (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    file_name   VARCHAR(255)                       COMMENT '备份文件名',
    file_size   BIGINT                             COMMENT '文件大小（字节）',
    note_count  INT                                COMMENT '备份笔记数量',
    backup_type VARCHAR(20) DEFAULT 'FULL'         COMMENT 'FULL全量/PARTIAL部分',
    status      VARCHAR(20) DEFAULT 'SUCCESS'      COMMENT 'SUCCESS/FAILED',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) COMMENT '备份操作记录表';

-- 10. 操作日志表
CREATE TABLE operation_log (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    module      VARCHAR(50)                        COMMENT '模块：NOTE/CATEGORY/TAG/AI/BACKUP',
    operation   VARCHAR(50)                        COMMENT '操作：ADD/UPDATE/DELETE/EXPORT/IMPORT',
    detail      VARCHAR(500),
    ip          VARCHAR(50),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) COMMENT '操作日志表';
