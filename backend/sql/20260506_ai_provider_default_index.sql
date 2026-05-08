USE xueji_db;

-- 修复 ai_provider_config.uk_user_default：旧设计 (user_id, is_default)
-- 会把同一用户多条非默认配置 (is_default=0) 判定为重复。
-- MySQL UNIQUE 允许多个 NULL，因此用 NULL 表示非默认、1 表示默认。

UPDATE ai_provider_config
SET is_default = NULL
WHERE is_default = 0;

ALTER TABLE ai_provider_config
    MODIFY is_default TINYINT DEFAULT NULL COMMENT '是否为该用户的默认配置：1默认 NULL非默认（每用户仅一条为1）';

