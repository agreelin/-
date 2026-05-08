# 学迹个人笔记知识库网站数据库 ER 关系说明

## 一、说明

本文档根据项目 `backend/sql` 建表脚本、后端实体类和业务字段命名整理数据库 ER 关系。当前 SQL 建表语句未声明显式 `FOREIGN KEY` 外键约束，因此本文中的 FK 关系表示由表字段和业务代码实际承载的逻辑关联关系。

## 二、数据表概览

| 序号 | 表名 | 中文含义 | 主键 | 主要关联字段 |
|---:|---|---|---|---|
| 1 | `sys_user` | 用户表 | `id` | `active_provider_id` |
| 2 | `email_verification_code` | 邮箱验证码表 | `id` | `email` |
| 3 | `admin_backup_record` | 管理员备份记录表 | `id` | `admin_user_id` |
| 4 | `ai_provider_template` | AI 提供商预设模板表 | `id` | 无 |
| 5 | `ai_provider_config` | 用户 AI 提供商配置表 | `id` | `user_id`、`template_id` |
| 6 | `user_login_log` | 用户登录记录表 | `id` | `user_id` |
| 7 | `note_category` | 笔记分类表 | `id` | `user_id`、`parent_id` |
| 8 | `note_tag` | 标签表 | `id` | `user_id` |
| 9 | `note_info` | 笔记主表 | `id` | `user_id`、`category_id` |
| 10 | `note_version` | 笔记历史版本表 | `id` | `note_id`、`user_id` |
| 11 | `note_tag_relation` | 笔记标签关联表 | `id` | `note_id`、`tag_id` |
| 12 | `note_link` | 笔记双向链接表 | `id` | `user_id`、`source_note_id`、`target_note_id` |
| 13 | `ai_chat_record` | AI 对话记录表 | `id` | `user_id`、`note_id` |
| 14 | `backup_record` | 数据备份记录表 | `id` | `user_id` |
| 15 | `operation_log` | 操作日志表 | `id` | `user_id` |
| 16 | `note_asset` | 笔记附件表 | `id` | `user_id`、`note_id` |

## 三、核心实体关系

### 1. 用户与登录记录

`sys_user.id` 与 `user_login_log.user_id` 构成一对多关系。一个用户可以产生多条登录记录，每条登录记录归属于一个用户。该表用于记录用户每日登录次数，并通过 `user_id` 与 `login_date` 唯一约束控制同一用户同一天只保留一条统计记录。

关系表示：

```text
sys_user(id) 1 ---- N user_login_log(user_id)
```

### 2. 用户与 AI 提供商配置

`sys_user.id` 与 `ai_provider_config.user_id` 构成一对多关系。一个用户可以配置多个 AI 提供商，每条 AI 配置记录归属于一个用户。

关系表示：

```text
sys_user(id) 1 ---- N ai_provider_config(user_id)
```

`sys_user.active_provider_id` 指向用户当前启用的 `ai_provider_config.id`。该字段用于记录用户当前选择的 AI 配置。

关系表示：

```text
ai_provider_config(id) 1 ---- N sys_user(active_provider_id)
```

### 3. AI 提供商模板与用户 AI 配置

`ai_provider_template.id` 与 `ai_provider_config.template_id` 构成一对多关系。系统提供 AI 提供商模板，用户配置可基于模板创建；当 `template_id` 为空时表示自定义提供商配置。

关系表示：

```text
ai_provider_template(id) 1 ---- N ai_provider_config(template_id)
```

### 4. 用户与笔记分类

`sys_user.id` 与 `note_category.user_id` 构成一对多关系。一个用户可以创建多个笔记分类，每个分类归属于一个用户。

关系表示：

```text
sys_user(id) 1 ---- N note_category(user_id)
```

### 5. 笔记分类自关联

`note_category.parent_id` 用于表示分类层级关系。`parent_id` 为 `0` 时表示根分类；当 `parent_id` 指向其他分类 `id` 时，表示当前分类是该分类的子分类。

关系表示：

```text
note_category(id) 1 ---- N note_category(parent_id)
```

### 6. 用户与笔记

`sys_user.id` 与 `note_info.user_id` 构成一对多关系。一个用户可以创建多篇笔记，每篇笔记归属于一个用户。

关系表示：

```text
sys_user(id) 1 ---- N note_info(user_id)
```

### 7. 分类与笔记

`note_category.id` 与 `note_info.category_id` 构成一对多关系。一个分类下可以包含多篇笔记，每篇笔记可归入一个分类。`category_id` 默认值为 `0`，表示未归入具体分类。

关系表示：

```text
note_category(id) 1 ---- N note_info(category_id)
```

### 8. 用户与标签

`sys_user.id` 与 `note_tag.user_id` 构成一对多关系。一个用户可以创建多个标签，每个标签归属于一个用户。

关系表示：

```text
sys_user(id) 1 ---- N note_tag(user_id)
```

### 9. 笔记与标签

笔记和标签之间通过 `note_tag_relation` 实现多对多关系。`note_tag_relation.note_id` 对应 `note_info.id`，`note_tag_relation.tag_id` 对应 `note_tag.id`。

关系表示：

```text
note_info(id) 1 ---- N note_tag_relation(note_id)
note_tag(id) 1 ---- N note_tag_relation(tag_id)
note_info N ---- N note_tag
```

### 10. 笔记与历史版本

`note_info.id` 与 `note_version.note_id` 构成一对多关系。一篇笔记可以保存多个历史版本，每个历史版本记录对应笔记在某次变更时的标题、内容、分类、封面、状态、字数等快照信息。

关系表示：

```text
note_info(id) 1 ---- N note_version(note_id)
```

`sys_user.id` 与 `note_version.user_id` 也构成一对多关系，用于标识历史版本所属用户。

```text
sys_user(id) 1 ---- N note_version(user_id)
```

### 11. 笔记与附件

`note_info.id` 与 `note_asset.note_id` 构成一对多关系。一篇笔记可以关联多个附件资源，附件表记录资源类型、文件名、MIME 类型、文件大小、存储路径、访问地址、SHA256 值和存储类型等信息。

关系表示：

```text
note_info(id) 1 ---- N note_asset(note_id)
```

`sys_user.id` 与 `note_asset.user_id` 构成一对多关系，用于标识附件所属用户。

```text
sys_user(id) 1 ---- N note_asset(user_id)
```

### 12. 笔记与 AI 对话记录

`note_info.id` 与 `ai_chat_record.note_id` 构成一对多关系。一篇笔记可以关联多条 AI 对话上下文记录，`note_id` 可以为空，表示该对话记录不绑定具体笔记。

关系表示：

```text
note_info(id) 1 ---- N ai_chat_record(note_id)
```

`sys_user.id` 与 `ai_chat_record.user_id` 构成一对多关系，用于区分不同用户的 AI 对话记录。

```text
sys_user(id) 1 ---- N ai_chat_record(user_id)
```

### 13. 用户与备份记录

`sys_user.id` 与 `backup_record.user_id` 构成一对多关系。一个用户可以产生多条数据备份记录，记录备份文件名、文件大小、笔记数量、备份类型和状态。

关系表示：

```text
sys_user(id) 1 ---- N backup_record(user_id)
```

### 14. 用户与操作日志

`sys_user.id` 与 `operation_log.user_id` 构成一对多关系。用户在笔记、分类、标签、AI、备份等模块中的操作会写入操作日志表。

关系表示：

```text
sys_user(id) 1 ---- N operation_log(user_id)
```

### 15. 管理员与管理员备份记录

`sys_user.id` 与 `admin_backup_record.admin_user_id` 构成一对多关系。管理员用户可以产生多条管理员备份记录，每条记录保存备份类型、文件名、路径、大小和状态。

关系表示：

```text
sys_user(id) 1 ---- N admin_backup_record(admin_user_id)
```

### 16. 用户与笔记链接

`sys_user.id` 与 `note_link.user_id` 构成一对多关系。笔记链接记录归属于创建该链接关系的用户。

关系表示：

```text
sys_user(id) 1 ---- N note_link(user_id)
```

### 17. 笔记与笔记链接

`note_link` 用于记录笔记之间的引用或关联关系。`source_note_id` 表示源笔记，`target_note_id` 表示目标笔记，两者都对应 `note_info.id`。

关系表示：

```text
note_info(id) 1 ---- N note_link(source_note_id)
note_info(id) 1 ---- N note_link(target_note_id)
```

从业务含义上看，`note_link` 表实现了笔记与笔记之间的自关联关系，一篇笔记可以引用多篇目标笔记，也可以被多篇其他笔记引用。

```text
note_info N ---- N note_info
```

### 18. 用户与邮箱验证码

`email_verification_code` 通过 `email` 字段保存验证码发送和验证记录。该表没有 `user_id` 字段，也没有在 SQL 中声明与 `sys_user` 的外键关系；它与用户注册流程的联系主要通过邮箱地址完成。

关系表示：

```text
sys_user(email) -- email_verification_code(email)
```

该关系为业务字段关联，不是数据库外键关系。

## 四、关系汇总

| 序号 | 主表 | 从表 | 关联字段 | 关系类型 | 说明 |
|---:|---|---|---|---|---|
| 1 | `sys_user` | `user_login_log` | `sys_user.id = user_login_log.user_id` | 1:N | 用户登录记录 |
| 2 | `sys_user` | `ai_provider_config` | `sys_user.id = ai_provider_config.user_id` | 1:N | 用户 AI 配置 |
| 3 | `ai_provider_template` | `ai_provider_config` | `ai_provider_template.id = ai_provider_config.template_id` | 1:N | AI 模板与用户配置 |
| 4 | `ai_provider_config` | `sys_user` | `ai_provider_config.id = sys_user.active_provider_id` | 1:N | 用户当前启用 AI 配置 |
| 5 | `sys_user` | `note_category` | `sys_user.id = note_category.user_id` | 1:N | 用户笔记分类 |
| 6 | `note_category` | `note_category` | `note_category.id = note_category.parent_id` | 1:N | 分类层级自关联 |
| 7 | `sys_user` | `note_info` | `sys_user.id = note_info.user_id` | 1:N | 用户笔记 |
| 8 | `note_category` | `note_info` | `note_category.id = note_info.category_id` | 1:N | 分类下的笔记 |
| 9 | `sys_user` | `note_tag` | `sys_user.id = note_tag.user_id` | 1:N | 用户标签 |
| 10 | `note_info` | `note_tag_relation` | `note_info.id = note_tag_relation.note_id` | 1:N | 笔记标签中间表 |
| 11 | `note_tag` | `note_tag_relation` | `note_tag.id = note_tag_relation.tag_id` | 1:N | 标签笔记中间表 |
| 12 | `note_info` | `note_version` | `note_info.id = note_version.note_id` | 1:N | 笔记历史版本 |
| 13 | `sys_user` | `note_version` | `sys_user.id = note_version.user_id` | 1:N | 用户历史版本 |
| 14 | `note_info` | `note_asset` | `note_info.id = note_asset.note_id` | 1:N | 笔记附件 |
| 15 | `sys_user` | `note_asset` | `sys_user.id = note_asset.user_id` | 1:N | 用户附件 |
| 16 | `note_info` | `ai_chat_record` | `note_info.id = ai_chat_record.note_id` | 1:N | 笔记 AI 对话 |
| 17 | `sys_user` | `ai_chat_record` | `sys_user.id = ai_chat_record.user_id` | 1:N | 用户 AI 对话 |
| 18 | `sys_user` | `backup_record` | `sys_user.id = backup_record.user_id` | 1:N | 用户备份记录 |
| 19 | `sys_user` | `operation_log` | `sys_user.id = operation_log.user_id` | 1:N | 用户操作日志 |
| 20 | `sys_user` | `admin_backup_record` | `sys_user.id = admin_backup_record.admin_user_id` | 1:N | 管理员备份记录 |
| 21 | `sys_user` | `note_link` | `sys_user.id = note_link.user_id` | 1:N | 用户笔记链接 |
| 22 | `note_info` | `note_link` | `note_info.id = note_link.source_note_id` | 1:N | 源笔记链接 |
| 23 | `note_info` | `note_link` | `note_info.id = note_link.target_note_id` | 1:N | 目标笔记链接 |
| 24 | `sys_user` | `email_verification_code` | `sys_user.email = email_verification_code.email` | 业务关联 | 注册验证码关联邮箱 |

## 五、多对多关系说明

系统中主要存在两类多对多关系：

1. 笔记与标签的多对多关系  
   由 `note_tag_relation` 表实现，`note_info` 通过 `note_tag_relation` 与 `note_tag` 建立关联。

2. 笔记与笔记的自关联关系  
   由 `note_link` 表实现，`source_note_id` 和 `target_note_id` 分别指向 `note_info.id`，用于支持笔记引用和知识图谱关系。

## 六、结论

本系统数据库以 `sys_user` 用户表为核心，向笔记、分类、标签、附件、AI 配置、AI 对话、登录记录、备份记录和操作日志等业务表扩展。笔记模块以 `note_info` 为核心，关联分类、标签、历史版本、附件、AI 对话和笔记链接，构成个人笔记知识库的主要数据结构。AI 模块通过系统级模板表 `ai_provider_template` 与用户级配置表 `ai_provider_config` 分离，实现系统预设和用户自定义配置并存。
