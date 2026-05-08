# 「学迹」个人知识库平台 · 后端完整开发 Plan

> **用途说明**：本文档为可直接交给 AI 执行代码生成的完整后端开发计划，涵盖项目结构、数据库设计、各模块接口与业务逻辑规范。

---

## 一、项目定位与架构说明

你需要开发「学迹」个人笔记知识库平台的完整后端服务。该系统对标 Obsidian 功能体系，核心能力包括：Markdown 笔记管理、双向链接（星链式知识图谱）、标签/分类体系、全文搜索、AI 写作辅助、完整数据备份导入导出、登录热力图统计。

**架构**：Spring Boot 3.x（Java 17）+ MyBatis-Plus + MySQL 8.x，前后端分离，提供 RESTful API。

---

## 二、技术栈与版本要求

| 技术 | 版本 |
|------|------|
| Java | 17 |
| Spring Boot | 3.2.5 |
| MyBatis-Plus | 3.5.7（使用 `mybatis-plus-spring-boot3-starter`） |
| MySQL | 8.0.x |
| Maven | 3.9.x |
| JWT (jjwt) | 0.12.5 |
| Hutool | 5.8.29 |
| Lombok | 最新稳定版 |
| SpringDoc OpenAPI | 2.5.0 |
| OkHttp（AI代理请求） | 4.12.0 |
| Jackson | 随 Spring Boot 版本 |
| commons-compress（ZIP） | 1.26.1 |

---

## 三、数据库配置

```
Host:     localhost:3306
Database: xueji_db
Username: root
Password: 使用环境变量 `XUEJI_DB_PASSWORD` 配置
字符集:   utf8mb4_unicode_ci
```

---

## 四、完整数据库建表 SQL

执行以下 SQL 创建所有数据表：

```sql
CREATE DATABASE IF NOT EXISTS xueji_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE xueji_db;

-- 1. 用户表
CREATE TABLE sys_user (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    username        VARCHAR(50) NOT NULL UNIQUE        COMMENT '登录用户名',
    password        VARCHAR(255) NOT NULL              COMMENT 'BCrypt加密密码',
    nickname        VARCHAR(50)                        COMMENT '昵称',
    email           VARCHAR(100)                       COMMENT '邮箱',
    avatar          VARCHAR(255)                       COMMENT '头像URL',
    ai_shortcut     VARCHAR(30)  DEFAULT 'Ctrl+Space'  COMMENT '调用AI的快捷键标识（前端用）',
    active_provider_id BIGINT DEFAULT NULL             COMMENT '当前激活的AI提供商配置ID（关联 ai_provider_config.id）',
    status          TINYINT DEFAULT 1                  COMMENT '1正常 0禁用',
    deleted         TINYINT DEFAULT 0,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '用户表';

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
    is_default   TINYINT DEFAULT 0                  COMMENT '是否为该用户的默认配置（每用户仅一条为1）',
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
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FULLTEXT INDEX ft_note_search (title, content) WITH PARSER ngram
) COMMENT '笔记主表' DEFAULT CHARSET=utf8mb4;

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
```

---

## 五、项目目录结构

```
xueji-backend/
├── pom.xml
└── src/main/
    ├── java/com/xueji/
    │   ├── XuejiApplication.java
    │   ├── common/
    │   │   ├── Result.java                    # 统一响应 {code, message, data}
    │   │   ├── ResultCode.java                # 枚举：SUCCESS=200, UNAUTHORIZED=401 等
    │   │   ├── PageResult.java                # 分页响应 {total, pages, current, records}
    │   │   └── BaseEntity.java                # 公共字段：id, createTime, updateTime, deleted
    │   ├── config/
    │   │   ├── MybatisPlusConfig.java         # 分页插件 + 乐观锁插件
    │   │   ├── SecurityConfig.java            # Spring Security + JWT过滤链
    │   │   ├── CorsConfig.java                # 跨域：允许 localhost:5173
    │   │   └── OkHttpConfig.java              # OkHttp Bean（AI代理请求用）
    │   ├── filter/
    │   │   └── JwtAuthenticationFilter.java   # JWT解析过滤器
    │   ├── exception/
    │   │   ├── GlobalExceptionHandler.java    # @RestControllerAdvice 全局异常
    │   │   └── BusinessException.java         # 自定义业务异常（code + message）
    │   ├── utils/
    │   │   ├── JwtUtils.java                  # 生成/解析/校验JWT
    │   │   ├── SecurityUtils.java             # 获取当前登录userId
    │   │   ├── MarkdownUtils.java             # 提取Markdown纯文本、解析[[链接]]
    │   │   └── ZipUtils.java                  # 文件打包/解压工具
    │   ├── entity/
    │   │   ├── SysUser.java
    │   │   ├── UserLoginLog.java
    │   │   ├── AiProviderTemplate.java        # 新增：AI提供商预设模板
    │   │   ├── AiProviderConfig.java          # 新增：用户AI提供商配置
    │   │   ├── NoteCategory.java
    │   │   ├── NoteTag.java
    │   │   ├── NoteInfo.java
    │   │   ├── NoteTagRelation.java
    │   │   ├── NoteLink.java
    │   │   ├── AiChatRecord.java
    │   │   ├── BackupRecord.java
    │   │   └── OperationLog.java
    │   ├── dto/
    │   │   ├── user/      UserRegisterDTO, UserLoginDTO, UserUpdateDTO, AiShortcutDTO
    │   │   ├── note/      NoteAddDTO, NoteUpdateDTO, NoteQueryDTO, NoteLinkDTO
    │   │   ├── category/  CategoryAddDTO, CategoryUpdateDTO
    │   │   ├── tag/       TagAddDTO, TagUpdateDTO
    │   │   ├── ai/        AiChatDTO, AiCompletionDTO, AiProviderConfigAddDTO, AiProviderConfigUpdateDTO
    │   │   └── backup/    BackupImportDTO
    │   ├── vo/
    │   │   ├── user/        UserVO, LoginVO
    │   │   ├── note/        NoteVO, NoteListVO, NoteGraphVO, NoteGraphNodeVO, NoteGraphEdgeVO
    │   │   ├── category/    CategoryVO, CategoryTreeVO
    │   │   ├── tag/         TagVO
    │   │   ├── ai/          AiChatVO, AiProviderTemplateVO, AiProviderConfigVO
    │   │   ├── statistics/  OverviewVO, HeatmapVO, HeatmapDayVO, CategoryStatVO
    │   │   └── backup/      BackupResultVO
    │   ├── mapper/
    │   │   ├── SysUserMapper.java
    │   │   ├── UserLoginLogMapper.java
    │   │   ├── AiProviderTemplateMapper.java  # 新增
    │   │   ├── AiProviderConfigMapper.java    # 新增
    │   │   ├── NoteCategoryMapper.java
    │   │   ├── NoteTagMapper.java
    │   │   ├── NoteInfoMapper.java
    │   │   ├── NoteTagRelationMapper.java
    │   │   ├── NoteLinkMapper.java
    │   │   ├── AiChatRecordMapper.java
    │   │   ├── BackupRecordMapper.java
    │   │   └── OperationLogMapper.java
    │   ├── service/
    │   │   ├── AuthService.java         + impl/AuthServiceImpl.java
    │   │   ├── UserService.java         + impl/UserServiceImpl.java
    │   │   ├── AiProviderService.java   + impl/AiProviderServiceImpl.java  # 新增
    │   │   ├── NoteService.java         + impl/NoteServiceImpl.java
    │   │   ├── NoteLinkService.java     + impl/NoteLinkServiceImpl.java
    │   │   ├── CategoryService.java     + impl/CategoryServiceImpl.java
    │   │   ├── TagService.java          + impl/TagServiceImpl.java
    │   │   ├── AiService.java           + impl/AiServiceImpl.java
    │   │   ├── BackupService.java       + impl/BackupServiceImpl.java
    │   │   └── StatisticsService.java   + impl/StatisticsServiceImpl.java
    │   └── controller/
    │       ├── AuthController.java            # /api/auth
    │       ├── UserController.java            # /api/user
    │       ├── AiProviderController.java      # /api/ai/providers（新增）
    │       ├── NoteController.java            # /api/notes
    │       ├── NoteLinkController.java        # /api/notes/links
    │       ├── CategoryController.java        # /api/categories
    │       ├── TagController.java             # /api/tags
    │       ├── AiController.java              # /api/ai
    │       ├── BackupController.java          # /api/backup
    │       └── StatisticsController.java      # /api/statistics
    └── resources/
        ├── application.yml
        └── mapper/
            ├── NoteInfoMapper.xml
            └── StatisticsMapper.xml
```

---

## 六、application.yml 完整配置

```yaml
server:
  port: 8080

spring:
  application:
    name: xueji-backend
  datasource:
    url: ${XUEJI_DB_URL:jdbc:mysql://localhost:3306/xueji_db?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false}
    username: ${XUEJI_DB_USERNAME:root}
    password: ${XUEJI_DB_PASSWORD:}
    driver-class-name: com.mysql.cj.jdbc.Driver
  servlet:
    multipart:
      max-file-size: 200MB
      max-request-size: 200MB
  jackson:
    date-format: yyyy-MM-dd HH:mm:ss
    time-zone: Asia/Shanghai

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  global-config:
    db-config:
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

jwt:
  secret: ${XUEJI_JWT_SECRET:change-this-secret-before-production}
  expiration: ${XUEJI_JWT_EXPIRATION:604800000}  # 7天（毫秒）

ai:
  default-base-url: https://api.openai.com/v1
  default-model: gpt-3.5-turbo
  timeout-seconds: 60
  system-prompt: |
    你是「学迹」知识库的AI写作助手。
    帮助用户整理笔记、补充知识点、生成摘要、提供写作建议。
    回答应简洁专业，优先使用Markdown格式。

backup:
  temp-dir: /tmp/xueji-backup
  max-file-size-mb: 500

springdoc:
  swagger-ui:
    path: /swagger-ui.html
  api-docs:
    path: /v3/api-docs
```

---

## 七、pom.xml 完整依赖

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.2.5</version>
</parent>

<properties>
    <java.version>17</java.version>
</properties>

<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>com.baomidou</groupId>
        <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
        <version>3.5.7</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>0.12.5</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>0.12.5</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>0.12.5</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
    <dependency>
        <groupId>cn.hutool</groupId>
        <artifactId>hutool-all</artifactId>
        <version>5.8.29</version>
    </dependency>
    <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
        <version>2.5.0</version>
    </dependency>
    <dependency>
        <groupId>com.squareup.okhttp3</groupId>
        <artifactId>okhttp</artifactId>
        <version>4.12.0</version>
    </dependency>
    <dependency>
        <groupId>org.apache.commons</groupId>
        <artifactId>commons-compress</artifactId>
        <version>1.26.1</version>
    </dependency>
    <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

---

## 八、各模块详细实现规范

### 模块一：用户认证与管理

#### AuthServiceImpl 实现

**`register(UserRegisterDTO dto)`**：
1. 检查 username 是否已存在，存在则抛出 `BusinessException("用户名已被占用")`
2. 密码使用 `BCryptPasswordEncoder` 加密
3. 保存用户，记录操作日志

**`login(UserLoginDTO dto)`**：
1. 根据 username 查询用户，不存在抛异常
2. 用 `passwordEncoder.matches()` 验证密码
3. 生成 JWT token（payload 中存 userId）
4. **异步写入 `user_login_log` 表**：查询今日是否已有记录，有则 `login_count+1`，无则新插入
5. 返回 `LoginVO { token, userInfo: UserVO }`

#### UserServiceImpl 实现

**`updateAiShortcut(Long userId, AiShortcutDTO dto)`**：
- 仅更新 `sys_user` 的 `ai_shortcut` 字段（快捷键配置）
- AI 的 apiKey / model / baseUrl 均已移至独立的 `ai_provider_config` 表管理

#### Controller 接口清单

```
POST   /api/auth/register          注册
POST   /api/auth/login             登录（写热力图记录）
GET    /api/user/info              获取当前用户信息
PUT    /api/user/info              更新昵称/邮箱/头像
PUT    /api/user/password          修改密码（需验证旧密码）
PUT    /api/user/ai-shortcut       更新AI快捷键配置
```

---

### 模块二：笔记核心功能（对标 Obsidian）

#### NoteServiceImpl 核心逻辑

**`addNote(Long userId, NoteAddDTO dto)`**：
1. 保存笔记到 `note_info`
2. 处理标签关联：`note_tag_relation` 批量插入
3. **解析 `[[双链]]`**：调用 `MarkdownUtils.extractWikiLinks(content)` 解析所有 `[[笔记标题]]` 语法，查询对应笔记ID，写入 `note_link` 表（source=当前笔记，target=被引用笔记）
4. 自动计算 `word_count`（纯文本字数）、生成 `summary`（去除Markdown标记后取前150字）
5. 记录操作日志

**`updateNote(Long userId, NoteUpdateDTO dto)`**：
1. 校验笔记归属（userId一致）
2. 更新笔记内容
3. **重新解析双链**：先删除该笔记作为 source 的所有 `note_link` 记录，再重新解析写入
4. 更新标签关联（先删后插）
5. 更新 `word_count` 和 `summary`

**`MarkdownUtils.extractWikiLinks(String content)`**：
- 使用正则 `\[\[([^\[\]]+)\]\]` 提取所有 `[[xxx]]` 中的标题文本
- 返回 `List<String>` 标题列表

#### Controller 接口清单

```
POST   /api/notes                  新建笔记
PUT    /api/notes/{id}             更新笔记
DELETE /api/notes/{id}             删除（逻辑删除）
GET    /api/notes/{id}             获取笔记详情（含标签列表、分类名、反向链接数）
GET    /api/notes                  分页列表（参数：keyword/categoryId/tagId/status/isStarred/pageNum/pageSize/sortBy）
GET    /api/notes/search           全文搜索（参数：keyword/pageNum/pageSize）
                                   使用 MySQL MATCH(title,content) AGAINST(? IN BOOLEAN MODE)
GET    /api/notes/recent           最近编辑的10条笔记
GET    /api/notes/starred          收藏的笔记列表（is_starred=1）
PUT    /api/notes/{id}/star        切换收藏状态
PUT    /api/notes/{id}/top         切换置顶状态
GET    /api/notes/unlinked         未被任何笔记链接的孤立笔记列表（对标Obsidian孤立节点）
```

---

### 模块三：双向链接 / 星链图谱（核心特色功能）

#### NoteLinkServiceImpl 实现

**`getGraphData(Long userId)`**：
- 查询用户所有笔记（只取 id、title、category_id 字段）作为节点
- 查询 `note_link` 表所有链接关系作为边
- 构建并返回 `NoteGraphVO`：

```java
public class NoteGraphVO {
    List<NoteGraphNodeVO> nodes;   // {id, title, categoryId, weight}
    List<NoteGraphEdgeVO> edges;   // {sourceId, targetId, linkText}
}
```

- 节点权重字段 `weight` = 该笔记被引用次数（入度）

**`getLinkedNotes(Long userId, Long noteId)`**：
- 查询以 noteId 为 **source** 的所有链接 → 正向引用笔记列表（"此笔记链接到"）
- 查询以 noteId 为 **target** 的所有链接 → 反向引用笔记列表（"链接到此笔记的"，即 Obsidian 的 Backlinks）
- 返回 `LinkedNotesVO { outgoing: List<NoteListVO>, incoming: List<NoteListVO> }`

**`addLink(Long userId, NoteLinkDTO dto)`**：
- 手动添加两笔记间的关联（支持用户手动建立链接，不仅限于 `[[]]` 语法）

**`parseAndSyncLinks(Long noteId, Long userId, String content)`**：
- 解析 content 中所有 `[[标题]]`，查询对应笔记 ID
- 删除该笔记 `source_note_id = noteId` 的所有旧链接
- 批量插入新链接记录
- 此方法由 NoteService 的 add/update 方法内部调用

#### Controller 接口清单

```
GET    /api/notes/graph                全局知识图谱数据（节点+边）
GET    /api/notes/{id}/links           获取单篇笔记的双向链接（正向+反向）
POST   /api/notes/links                手动添加笔记关联
DELETE /api/notes/links/{linkId}       删除关联
GET    /api/notes/{id}/backlinks       仅获取反向链接（Backlinks面板用）
```

---

### 模块四：分类管理

#### CategoryServiceImpl 实现

**`getCategoryTree(Long userId)`**：
- 查询该用户所有分类（`deleted=0`）
- 在 Java 内存中递归构建树结构（`parent_id=0` 为根节点）
- 每个节点附带 `noteCount`（联表查询 `note_info` 中该分类的笔记数）
- 返回 `List<CategoryTreeVO>`，`CategoryTreeVO` 含 `children` 字段

**`deleteCategory(Long userId, Long categoryId)`**：
- 检查是否有子分类，有则拒绝（或递归删除，根据 DTO 中的 `forceDelete` 参数决定）
- 检查是否有关联笔记，若有则将笔记 `category_id` 置为 0（未分类）

#### Controller 接口清单

```
POST   /api/categories             新建分类
PUT    /api/categories/{id}        更新分类
DELETE /api/categories/{id}        删除分类（?force=true 强制删除含子级）
GET    /api/categories/tree        树形分类（含笔记数量）
GET    /api/categories             平铺分类列表
PUT    /api/categories/sort        批量更新排序（接收 [{id, sortOrder}] 列表）
```

---

### 模块五：标签管理

#### Controller 接口清单

```
POST   /api/tags                   新建标签
PUT    /api/tags/{id}              更新标签（名称/颜色）
DELETE /api/tags/{id}              删除标签（同步删除关联关系）
GET    /api/tags                   标签列表（含每个标签的 noteCount）
GET    /api/tags/cloud             标签云数据（{name, count, color} 按count降序）
```

---

### 模块五点五：AI 提供商配置管理（新增核心模块）

#### 设计说明

系统拆分为两张表：`ai_provider_template`（系统级预设模板，只读）和 `ai_provider_config`（用户级个人配置，可读写）。用户在设置页面从模板中选择提供商一键填入默认地址，再填入自己的 API Key 即可完成配置。每个用户可同时配置多个提供商（如同时配置 DeepSeek 和 OpenAI），并可切换默认激活的提供商。

#### AiProviderServiceImpl 实现

**`getTemplates()`**：
- 查询 `ai_provider_template` 表全部 `is_active=1` 的记录
- 按 `sort_order` 升序返回，作为前端"选择提供商"下拉选项的数据源
- 返回 `List<AiProviderTemplateVO>`，每条含：`id, name, slug, baseUrl, models（JSON数组）, defaultModel, apiDocUrl, logoUrl`

**`getUserConfigs(Long userId)`**：
- 查询 `ai_provider_config` 表中 `user_id=userId AND deleted=0` 的所有记录
- 联查 `ai_provider_template` 获取模板名称/logo
- 返回 `List<AiProviderConfigVO>`，**api_key 字段脱敏处理**：仅返回前4位和后4位，中间替换为 `****`，例如 `sk-a****cde`
- 标注哪一条是当前默认 `is_default=1`

**`addConfig(Long userId, AiProviderConfigAddDTO dto)`**：
- dto 字段：`templateId（可为null）, alias, baseUrl, apiKey, model`
- 若 `templateId` 不为空，校验模板存在且 `is_active=1`
- 若用户尚无任何配置，自动将此条设为默认（`is_default=1`），同时更新 `sys_user.active_provider_id`
- 插入 `ai_provider_config` 记录

**`updateConfig(Long userId, Long configId, AiProviderConfigUpdateDTO dto)`**：
- 校验记录归属于当前用户
- 更新 `alias, baseUrl, apiKey, model` 字段（apiKey 为空字符串时不更新，保留原值）

**`deleteConfig(Long userId, Long configId)`**：
- 逻辑删除
- 若删除的是默认配置（`is_default=1`），则将该用户剩余配置中 `id` 最小的一条设为新默认；若无其他配置，则 `sys_user.active_provider_id` 置为 NULL

**`setDefaultConfig(Long userId, Long configId)`**：
- 将该用户所有配置的 `is_default` 置为 0
- 将指定 `configId` 的 `is_default` 置为 1
- 更新 `sys_user.active_provider_id = configId`

**`testConnection(Long userId, Long configId)`**：
- 取出对应配置的 `apiKey, baseUrl, model`
- 构造一个最小化请求：`{"model": model, "messages": [{"role":"user","content":"hi"}], "max_tokens": 5}`
- 使用 OkHttp 发送到 `baseUrl/chat/completions`，设置5秒超时
- 返回 `TestResultVO { success: boolean, latencyMs: long, errorMessage: String }`

#### AiService 中的调用逻辑变更

`AiServiceImpl.chat()` 及所有 AI 调用方法中，**不再从 `sys_user` 读取 ai_api_key/ai_model/ai_base_url**，改为：
1. 查询 `sys_user.active_provider_id` 获取当前激活的配置ID
2. 若为 NULL，抛出 `BusinessException("请先在「设置 → AI配置」中添加至少一个AI提供商配置")`
3. 根据 configId 查询 `ai_provider_config` 获取 `baseUrl, apiKey, model`
4. 使用这三个值构建请求

#### Controller 接口清单

```
GET    /api/ai/providers/templates          获取系统预设提供商模板列表（无需认证，公开接口）
GET    /api/ai/providers/configs            获取当前用户的所有提供商配置（apiKey脱敏）
POST   /api/ai/providers/configs            新增提供商配置
PUT    /api/ai/providers/configs/{id}       更新提供商配置
DELETE /api/ai/providers/configs/{id}       删除提供商配置
PUT    /api/ai/providers/configs/{id}/default  设为默认提供商
POST   /api/ai/providers/configs/{id}/test  测试连接（发送最小化请求验证API Key可用性）
```

---

### 模块六：AI 写作助手

#### 设计说明

后端作为 AI 请求的代理层，通过查询用户当前激活的 `ai_provider_config` 记录获取 `baseUrl`、`apiKey`、`model`，不再从 `sys_user` 读取。支持流式响应（SSE），使用 OkHttp 转发流式数据。快捷键配置存储在用户表，仅为前端参考配置，真正的快捷键逻辑在前端实现。

#### AiServiceImpl 实现

**`chat(Long userId, AiChatDTO dto, HttpServletResponse response)`**：
1. 查询 `sys_user.active_provider_id`，若为 NULL 抛出 `BusinessException("请先在「设置 → AI配置」中添加AI提供商配置")`
2. 根据 `active_provider_id` 查询 `ai_provider_config`，获取 `baseUrl`、`apiKey`、`model`
3. 构建 OpenAI 兼容格式请求体：

```json
{
  "model": "用户配置的model",
  "stream": true,
  "messages": [
    {"role": "system", "content": "系统提示词"},
    {"role": "user", "content": "用户当前输入"}
  ]
}
```

4. 使用 OkHttp 发起请求到 `ai_base_url/chat/completions`，Header: `Authorization: Bearer {api_key}`
5. 设置 response `Content-Type` 为 `text/event-stream;charset=UTF-8`，将 AI 返回的 SSE 流数据直接转发给前端
6. 完成后异步保存对话记录到 `ai_chat_record` 表

**`summarize(Long userId, Long noteId)`**：
1. 查询笔记内容，使用 `MarkdownUtils` 提取纯文本
2. 构造 prompt：`"请为以下笔记生成一段100字以内的摘要：\n\n{纯文本}"`
3. 调用 AI API（非流式），返回摘要文本，同时更新 `note_info.summary` 字段

**`continueWriting(Long userId, AiCompletionDTO dto)`**：
- dto 包含：`noteId`、`selectedText`（光标前的上下文文本）、`instruction`（用户指令，可为空）
- 构造 prompt，根据上下文续写或按指令处理，流式返回

#### Controller 接口清单

```
POST   /api/ai/chat                    AI对话（SSE流式响应）
                                       请求体：{sessionId, noteId(可选), message, history:[{role,content}]}
POST   /api/ai/summarize/{noteId}      AI生成并更新笔记摘要
POST   /api/ai/continue                AI续写（流式）
                                       请求体：{noteId, selectedText, instruction}
POST   /api/ai/polish                  AI润色选中文本（流式）
                                       请求体：{text, style: "formal/casual/concise"}
POST   /api/ai/expand                  AI扩展知识点（流式）
                                       请求体：{text, noteId}
GET    /api/ai/history/{sessionId}     获取对话历史
DELETE /api/ai/history/{sessionId}     清空对话历史
```

---

### 模块七：完整数据备份与导入（支持完全迁移）

#### 设计说明

备份文件为 `.xueji` 格式（本质是 ZIP 文件），内部包含完整的 JSON 数据和 Markdown 文件，支持跨平台完全迁移。

#### 备份文件内部结构

```
xueji-backup-{userId}-{timestamp}.xueji   （ZIP格式，改后缀）
├── manifest.json          # 备份元数据
├── data/
│   ├── notes.json         # 所有笔记（含content）
│   ├── categories.json    # 分类树
│   ├── tags.json          # 标签列表
│   └── links.json         # 双向链接关系
└── markdown/              # 按分类组织的Markdown文件（人类可读）
    ├── 未分类/
    │   └── 笔记标题.md
    └── {分类名}/
        └── {子分类名}/
            └── 笔记标题.md
```

#### manifest.json 结构

```json
{
  "version": "1.0",
  "platform": "xueji",
  "exportTime": "2024-01-01T00:00:00",
  "userId": 1,
  "nickname": "用户昵称",
  "stats": {
    "noteCount": 100,
    "categoryCount": 10,
    "tagCount": 20,
    "linkCount": 50
  }
}
```

#### BackupServiceImpl 实现

**`exportFullBackup(Long userId, HttpServletResponse response)`**：
1. 查询该用户所有笔记（`deleted=0`）、分类、标签、标签关联、链接关系
2. 序列化为对应 JSON 文件
3. 生成按分类组织的 Markdown 文件目录结构
4. 使用 `ZipUtils` 打包为 ZIP，文件名 `xueji-backup-{userId}-{yyyyMMddHHmmss}.xueji`
5. 设置 response：`Content-Type: application/octet-stream`，`Content-Disposition: attachment; filename=...`
6. 记录到 `backup_record` 表

**`importFromBackup(Long userId, MultipartFile file)`**：
1. 校验文件格式（读取 `manifest.json` 中的 `platform` 字段必须为 `"xueji"`，版本兼容性检查）
2. 解压 ZIP 到临时目录
3. 解析 `data/notes.json`、`data/categories.json`、`data/tags.json`、`data/links.json`
4. **导入策略**：采用"合并模式"——分类/标签按名称去重，笔记按标题+createTime判断是否已存在
5. 按顺序导入：① 分类 → ② 标签 → ③ 笔记（建立旧ID到新ID的映射Map）→ ④ 标签关联（用映射Map转换ID）→ ⑤ 链接关系（用映射Map转换ID）
6. 清理临时目录，返回导入统计结果 `BackupResultVO { importedNotes, importedCategories, importedTags, skippedNotes, failedNotes }`
7. 记录操作日志

#### Controller 接口清单

```
GET    /api/backup/export              导出全量备份（返回.xueji文件下载流）
POST   /api/backup/import              导入备份文件（multipart/form-data，接收.xueji文件）
GET    /api/backup/export/markdown     仅导出Markdown ZIP（按分类文件夹组织）
GET    /api/backup/records             备份操作历史记录
```

---

### 模块八：统计与热力图

#### StatisticsServiceImpl 实现

**`getLoginHeatmap(Long userId, int year)`**：
- 查询 `user_login_log` 表中该用户指定年份的所有记录
- 返回 `HeatmapVO { year, data: List<HeatmapDayVO> }`
- `HeatmapDayVO { date: "2024-01-15", count: 3 }`，count 为当日登录次数，用于热力图深浅
- 前端使用类似 GitHub 贡献图的方式渲染（按周排列的方格，count越大颜色越深）

**`getOverview(Long userId)`** 返回以下数据：
- 笔记总数、草稿数、收藏数
- 分类总数、标签总数
- 双向链接总数
- 本周/本月新增笔记数
- 总字数统计（`SUM word_count`）
- 最近30天每天笔记新增趋势（按 `create_time` 按天 `GROUP BY`）
- 各分类笔记数量 TOP10
- 使用最多标签 TOP10
- 知识图谱连接度最高笔记 TOP5（按入度+出度之和排序）

**`getMonthlyStats(Long userId, int year)`**：
- 按月统计全年笔记新增数量，返回12个月的数据数组

#### Controller 接口清单

```
GET    /api/statistics/overview              首页总览数据
GET    /api/statistics/heatmap?year=2024     登录热力图（默认当年）
GET    /api/statistics/monthly?year=2024     全年按月统计
GET    /api/statistics/trend?days=30         最近N天笔记创建趋势
```

---

## 九、安全配置详细规范

#### SecurityConfig.java 放行路径

```java
// 完全放行（无需Token）
"/api/auth/register",
"/api/auth/login",
"/swagger-ui/**",
"/v3/api-docs/**",
"/swagger-ui.html"

// 其余所有路径需要JWT认证
```

#### JwtAuthenticationFilter.java 逻辑

1. 提取 Header：`Authorization: Bearer <token>`
2. 使用 `JwtUtils.getUserIdFromToken(token)` 解析 userId
3. 从数据库加载用户（或直接用userId构建 Authentication）
4. 将 `UsernamePasswordAuthenticationToken` 存入 `SecurityContextHolder`

#### JwtUtils.java

```java
// 使用 HMAC-SHA256，密钥从 application.yml 读取
// generateToken(Long userId)    → 生成Token，payload的subject存储userId字符串
// getUserIdFromToken(String token) → 解析返回userId
// validateToken(String token)   → 校验有效性，过期或非法返回false
```

#### CorsConfig.java

- 允许来源：`http://localhost:5173`（Vue3 Vite 开发服务器）
- 允许方法：GET, POST, PUT, DELETE, OPTIONS, PATCH
- 允许所有请求头，暴露响应头：Authorization
- `allowCredentials: true`，maxAge: 3600

#### 业务层安全校验原则

所有 Service 方法在操作数据前必须校验 `record.getUserId().equals(userId)`，不一致则抛出 `BusinessException(403, "无权操作此资源")`。

---

## 十、统一响应体与异常处理

#### Result.java

```java
@Data
public class Result<T> {
    private Integer code;
    private String message;
    private T data;

    public static <T> Result<T> success(T data)  { ... }
    public static <T> Result<T> success()         { ... }
    public static <T> Result<T> fail(String message) { ... }
    public static <T> Result<T> fail(Integer code, String message) { ... }
}
```

#### GlobalExceptionHandler.java 处理以下异常

| 异常类型 | 返回状态 | 说明 |
|---------|---------|------|
| `BusinessException` | 自定义code | 返回自定义 code + message |
| `MethodArgumentNotValidException` | 400 | 提取第一个字段校验错误 |
| `AccessDeniedException` | 403 | 无权访问 |
| `ExpiredJwtException` | 401 | message: "登录已过期，请重新登录" |
| `Exception` | 500 | message: "服务器内部错误" |

---

## 十一、关键工具类实现规范

#### MarkdownUtils.java

```java
// extractWikiLinks(String content)
//   正则：\[\[([^\[\]|]+)(?:\|[^\[\]]+)?\]\]
//   支持 [[标题]] 和 [[标题|别名]] 两种格式，返回 List<String> 标题列表

// extractPlainText(String markdown)
//   移除所有Markdown标记，返回纯文本（用于摘要生成和字数统计）

// generateSummary(String content, int maxLength)
//   提取纯文本后截取前 maxLength 字符

// countWords(String content)
//   中文按字统计，英文按单词统计
```

#### ZipUtils.java

```java
// createZip(Map<String, byte[]> files, OutputStream out)
//   将多个文件（路径→内容）写入ZIP流

// extractZip(MultipartFile file, String targetDir)
//   解压到指定目录，返回解压后的根目录路径

// addDirectory(ZipArchiveOutputStream zos, String dirName)
//   添加目录条目
```

---

## 十二、完整 API 接口总览

| 模块 | Method | Path | 说明 |
|------|--------|------|------|
| 认证 | POST | /api/auth/register | 注册 |
| 认证 | POST | /api/auth/login | 登录（记录热力图） |
| 用户 | GET | /api/user/info | 当前用户信息 |
| 用户 | PUT | /api/user/info | 更新基本信息 |
| 用户 | PUT | /api/user/password | 修改密码 |
| 用户 | PUT | /api/user/ai-shortcut | 配置AI快捷键 |
| AI提供商 | GET | /api/ai/providers/templates | 系统预设模板列表（公开） |
| AI提供商 | GET | /api/ai/providers/configs | 当前用户所有配置（脱敏） |
| AI提供商 | POST | /api/ai/providers/configs | 新增提供商配置 |
| AI提供商 | PUT | /api/ai/providers/configs/{id} | 更新配置 |
| AI提供商 | DELETE | /api/ai/providers/configs/{id} | 删除配置 |
| AI提供商 | PUT | /api/ai/providers/configs/{id}/default | 设为默认 |
| AI提供商 | POST | /api/ai/providers/configs/{id}/test | 测试连接 |
| 笔记 | POST | /api/notes | 新建（解析双链） |
| 笔记 | PUT | /api/notes/{id} | 更新（重新解析双链） |
| 笔记 | DELETE | /api/notes/{id} | 删除 |
| 笔记 | GET | /api/notes/{id} | 详情 |
| 笔记 | GET | /api/notes | 分页列表 |
| 笔记 | GET | /api/notes/search | 全文搜索 |
| 笔记 | GET | /api/notes/recent | 最近编辑 |
| 笔记 | GET | /api/notes/starred | 收藏列表 |
| 笔记 | PUT | /api/notes/{id}/star | 切换收藏 |
| 笔记 | PUT | /api/notes/{id}/top | 切换置顶 |
| 笔记 | GET | /api/notes/unlinked | 孤立笔记 |
| 图谱 | GET | /api/notes/graph | 全局知识图谱数据 |
| 图谱 | GET | /api/notes/{id}/links | 笔记双向链接 |
| 图谱 | GET | /api/notes/{id}/backlinks | 反向链接 |
| 图谱 | POST | /api/notes/links | 手动添加关联 |
| 图谱 | DELETE | /api/notes/links/{linkId} | 删除关联 |
| 分类 | POST | /api/categories | 新建 |
| 分类 | PUT | /api/categories/{id} | 更新 |
| 分类 | DELETE | /api/categories/{id} | 删除 |
| 分类 | GET | /api/categories/tree | 树形列表 |
| 分类 | GET | /api/categories | 平铺列表 |
| 分类 | PUT | /api/categories/sort | 批量排序 |
| 标签 | POST | /api/tags | 新建 |
| 标签 | PUT | /api/tags/{id} | 更新 |
| 标签 | DELETE | /api/tags/{id} | 删除 |
| 标签 | GET | /api/tags | 列表（含笔记数） |
| 标签 | GET | /api/tags/cloud | 标签云 |
| AI | POST | /api/ai/chat | 对话（SSE流式） |
| AI | POST | /api/ai/summarize/{noteId} | 生成摘要 |
| AI | POST | /api/ai/continue | 续写（SSE流式） |
| AI | POST | /api/ai/polish | 润色（SSE流式） |
| AI | POST | /api/ai/expand | 扩展（SSE流式） |
| AI | GET | /api/ai/history/{sessionId} | 对话历史 |
| AI | DELETE | /api/ai/history/{sessionId} | 清空历史 |
| 备份 | GET | /api/backup/export | 导出.xueji备份 |
| 备份 | POST | /api/backup/import | 导入.xueji备份 |
| 备份 | GET | /api/backup/export/markdown | 导出Markdown ZIP |
| 备份 | GET | /api/backup/records | 备份记录 |
| 统计 | GET | /api/statistics/overview | 首页总览 |
| 统计 | GET | /api/statistics/heatmap | 登录热力图 |
| 统计 | GET | /api/statistics/monthly | 全年月度统计 |
| 统计 | GET | /api/statistics/trend | 近N天趋势 |

---

## 十三、启动验证清单

开发完成后依次验证以下内容：

- [ ] `mvn clean package -DskipTests` 打包无报错
- [ ] 启动应用，MySQL 自动连接成功，控制台无异常
- [ ] 访问 `http://localhost:8080/swagger-ui.html` 确认所有接口可见
- [ ] `POST /api/auth/register` → 注册用户成功
- [ ] `POST /api/auth/login` → 返回 token，`user_login_log` 表有记录
- [ ] `GET /api/ai/providers/templates` → 返回4条预置模板（DeepSeek/Gemini/OpenAI/Claude）
- [ ] `POST /api/ai/providers/configs` → 新增一条配置，`ai_provider_config` 表有记录，`sys_user.active_provider_id` 自动更新
- [ ] `GET /api/ai/providers/configs` → 返回配置列表，apiKey 已脱敏
- [ ] `POST /api/ai/providers/configs/{id}/test` → 测试连接返回 `success: true`（需有效apiKey）
- [ ] 携带 token，`POST /api/notes` 新建含 `[[另一笔记]]` 的笔记 → `note_link` 表有记录
- [ ] `GET /api/notes/graph` → 返回节点和边数据结构正确
- [ ] `POST /api/ai/chat` → SSE 流式响应正常（依赖已配置的默认提供商）
- [ ] `GET /api/backup/export` → 成功下载 `.xueji` 文件，解压后结构正确
- [ ] `POST /api/backup/import` → 上传刚导出的文件，返回导入统计，数据完整
- [ ] `GET /api/statistics/heatmap` → 返回当年登录热力图数据

---

> **执行说明**：请严格按照上述规范完整实现所有模块，每个 Service 实现类都需要完整的业务逻辑，不能只写接口声明。双向链接解析、SSE 流式 AI 转发、`.xueji` 备份导入导出是本项目的核心难点，需要重点保障实现正确性。**AI提供商配置管理模块（模块五点五）** 是本次新增的核心功能，需确保：① 系统启动时 `ai_provider_template` 表存在四条预置数据；② `ai_provider_config` 的 apiKey 在响应时必须脱敏；③ `AiServiceImpl` 中所有 AI 调用统一通过 `active_provider_id` 获取配置，不得硬编码或从 `sys_user` 中读取 AI 配置字段。
