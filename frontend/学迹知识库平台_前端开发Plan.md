# 「学迹」个人知识库平台 · 前端完整开发 Plan

> **用途说明**：本文档为可直接交给 AI 执行代码生成的完整前端开发计划。参考图风格：深色暖棕底色、橙色系主题色、圆角卡片、多主题面板，整体为「温暖人文」设计语言。

---

## 一、技术栈与版本要求

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.4.x | 使用 Composition API + `<script setup>` |
| Vite | 5.x | 构建工具 |
| Vue Router | 4.x | 路由管理 |
| Pinia | 2.x | 状态管理 |
| Axios | 1.6.x | HTTP 请求 |
| md-editor-v3 | 4.x | Markdown 编辑器 + 预览 |
| D3.js | 7.x | 知识图谱星链可视化 |
| ECharts | 5.x | 热力图、统计图表 |
| VueUse | 10.x | 组合式工具函数 |
| unplugin-auto-import | 最新 | 自动按需导入 |
| unplugin-vue-components | 最新 | 组件自动注册 |

> **不使用** 任何 UI 组件库（Element Plus / Ant Design 等），所有组件完全自行实现，保证视觉风格高度统一。

---

## 二、设计系统规范（Design Tokens）

### 2.1 主题色彩变量

系统支持**五套主题**，通过在 `<html>` 根元素设置 `data-theme` 属性切换。所有颜色使用 CSS 变量定义。

```css
/* ===== 主题一：温暖人文（默认，参考图风格） ===== */
[data-theme="warm"] {
  --bg-primary:    #1e1a16;   /* 最深底色，主背景 */
  --bg-secondary:  #2a241d;   /* 侧边栏、卡片背景 */
  --bg-tertiary:   #332c23;   /* 悬停态、输入框背景 */
  --bg-card:       #2e271f;   /* 普通卡片 */
  --accent:        #e8834a;   /* 主题色，橙色 */
  --accent-light:  #f0a070;   /* 浅橙，hover态 */
  --accent-dim:    rgba(232,131,74,0.15); /* 橙色半透明，选中背景 */
  --text-primary:  #f0e8dc;   /* 主文字 */
  --text-secondary:#a89880;   /* 次要文字 */
  --text-muted:    #6b5f52;   /* 占位符、禁用 */
  --border:        rgba(255,255,255,0.06);
  --shadow:        0 4px 24px rgba(0,0,0,0.4);
  --radius-sm:     8px;
  --radius-md:     12px;
  --radius-lg:     16px;
  --radius-xl:     20px;
}

/* ===== 主题二：极简主义 ===== */
[data-theme="minimal"] {
  --bg-primary:    #f5f5f5;
  --bg-secondary:  #ffffff;
  --bg-tertiary:   #ebebeb;
  --bg-card:       #ffffff;
  --accent:        #1a1a1a;
  --accent-light:  #333333;
  --accent-dim:    rgba(0,0,0,0.06);
  --text-primary:  #0d0d0d;
  --text-secondary:#666666;
  --text-muted:    #aaaaaa;
  --border:        rgba(0,0,0,0.08);
  --shadow:        0 2px 12px rgba(0,0,0,0.08);
  --radius-sm:     8px;
  --radius-md:     12px;
  --radius-lg:     16px;
  --radius-xl:     20px;
}

/* ===== 主题三：暗夜科技 ===== */
[data-theme="dark-tech"] {
  --bg-primary:    #0d0d0f;
  --bg-secondary:  #141418;
  --bg-tertiary:   #1c1c22;
  --bg-card:       #16161b;
  --accent:        #ff6b35;
  --accent-light:  #ff8f5e;
  --accent-dim:    rgba(255,107,53,0.12);
  --text-primary:  #e8e8f0;
  --text-secondary:#7878a0;
  --text-muted:    #44445a;
  --border:        rgba(255,255,255,0.05);
  --shadow:        0 4px 32px rgba(0,0,0,0.6);
  --radius-sm:     8px;
  --radius-md:     12px;
  --radius-lg:     16px;
  --radius-xl:     20px;
}

/* ===== 主题四：自然森林 ===== */
[data-theme="forest"] {
  --bg-primary:    #131a15;
  --bg-secondary:  #1a2318;
  --bg-tertiary:   #222e1f;
  --bg-card:       #1e2a1b;
  --accent:        #5daa6f;
  --accent-light:  #7dc48e;
  --accent-dim:    rgba(93,170,111,0.15);
  --text-primary:  #dceedd;
  --text-secondary:#7a9e7e;
  --text-muted:    #4a6b4e;
  --border:        rgba(255,255,255,0.06);
  --shadow:        0 4px 24px rgba(0,0,0,0.45);
  --radius-sm:     8px;
  --radius-md:     12px;
  --radius-lg:     16px;
  --radius-xl:     20px;
}

/* ===== 主题五：清新海洋 ===== */
[data-theme="ocean"] {
  --bg-primary:    #0d1520;
  --bg-secondary:  #101d2e;
  --bg-tertiary:   #152538;
  --bg-card:       #122033;
  --accent:        #38b2d8;
  --accent-light:  #60c8e8;
  --accent-dim:    rgba(56,178,216,0.15);
  --text-primary:  #d0eaf8;
  --text-secondary:#6898b8;
  --text-muted:    #3a5a78;
  --border:        rgba(255,255,255,0.06);
  --shadow:        0 4px 24px rgba(0,0,0,0.5);
  --radius-sm:     8px;
  --radius-md:     12px;
  --radius-lg:     16px;
  --radius-xl:     20px;
}
```

### 2.2 字体规范

```css
/* 引入字体（index.html 中通过 CDN 加载） */
/* 标题字体：LXGW WenKai（霞鹜文楷）—— 与"温暖人文"气质契合 */
/* 正文字体：Noto Sans SC —— 清晰易读 */
/* 代码字体：JetBrains Mono */

:root {
  --font-display: 'LXGW WenKai', 'STKaiti', serif;
  --font-body:    'Noto Sans SC', 'PingFang SC', sans-serif;
  --font-code:    'JetBrains Mono', 'Fira Code', monospace;
  --font-ui:      'Noto Sans SC', sans-serif;
}
```

### 2.3 全局过渡动画变量

```css
:root {
  --transition-fast:   0.15s ease;
  --transition-normal: 0.25s ease;
  --transition-slow:   0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
```

---

## 三、项目目录结构

```
xueji-frontend/
├── index.html
├── vite.config.js
├── package.json
└── src/
    ├── main.js                        # 挂载 Vue App，注册插件
    ├── App.vue                        # 根组件，主题初始化逻辑
    ├── assets/
    │   ├── styles/
    │   │   ├── tokens.css             # 所有 CSS 变量（五套主题）
    │   │   ├── global.css             # Reset + 全局基础样式
    │   │   ├── typography.css         # 字体引入 + 排版规则
    │   │   └── animations.css         # 全局动画关键帧
    │   └── icons/                     # SVG 图标（纯 SVG，不依赖图标库）
    ├── router/
    │   └── index.js                   # 路由表 + 路由守卫
    ├── stores/
    │   ├── auth.js                    # 用户信息、token、登录状态
    │   ├── theme.js                   # 主题/明暗模式，持久化到 localStorage
    │   ├── note.js                    # 笔记列表、当前编辑笔记
    │   ├── category.js                # 分类树
    │   └── ui.js                      # 全局UI状态（侧边栏折叠、模态框等）
    ├── api/
    │   ├── request.js                 # Axios 实例 + 拦截器
    │   ├── auth.js
    │   ├── note.js
    │   ├── category.js
    │   ├── tag.js
    │   ├── ai.js                      # 包含 SSE 流式请求封装
    │   ├── aiProvider.js
    │   ├── backup.js
    │   └── statistics.js
    ├── utils/
    │   ├── sseClient.js               # SSE 流式响应工具（AI对话用）
    │   ├── wikiLinkParser.js          # 解析 [[标题]] 语法，用于编辑器联想
    │   ├── debounce.js
    │   └── format.js                  # 日期、字数格式化
    ├── composables/
    │   ├── useTheme.js                # 主题切换逻辑
    │   ├── useAiChat.js               # AI 对话 + SSE 流状态管理
    │   ├── useNoteGraph.js            # 知识图谱 D3 渲染逻辑
    │   ├── useHeatmap.js              # ECharts 热力图
    │   ├── useKeyboard.js             # 全局快捷键监听
    │   └── useAutoSave.js             # 笔记自动保存（防抖3秒）
    ├── layouts/
    │   ├── AppLayout.vue              # 主布局（侧边栏 + 顶栏 + 内容区）
    │   ├── AuthLayout.vue             # 登录/注册页布局（全屏居中）
    │   └── BlankLayout.vue            # 空白布局（用于图谱全屏等）
    ├── views/
    │   ├── auth/
    │   │   ├── LoginView.vue
    │   │   └── RegisterView.vue
    │   ├── home/
    │   │   └── HomeView.vue           # 首页/仪表盘
    │   ├── notes/
    │   │   ├── NoteListView.vue       # 笔记列表页
    │   │   ├── NoteEditView.vue       # 笔记编辑页（含md-editor-v3）
    │   │   └── NoteDetailView.vue     # 笔记详情/只读预览页
    │   ├── graph/
    │   │   └── GraphView.vue          # 全局知识图谱（D3星链，全屏）
    │   ├── search/
    │   │   └── SearchView.vue         # 全文搜索结果页
    │   └── settings/
    │       ├── SettingsView.vue       # 设置总页（含左侧导航标签页）
    │       ├── ProfileSettings.vue    # 个人信息设置
    │       ├── AppearanceSettings.vue # 外观设置（主题/明暗）
    │       ├── AiSettings.vue         # AI提供商配置
    │       └── BackupSettings.vue     # 备份导出导入
    └── components/
        ├── common/
        │   ├── XButton.vue            # 基础按钮（variant: primary/ghost/danger）
        │   ├── XInput.vue             # 输入框
        │   ├── XModal.vue             # 模态框（teleport到body）
        │   ├── XToast.vue             # 消息提示（顶部弹出）
        │   ├── XTooltip.vue           # 悬浮提示
        │   ├── XDropdown.vue          # 下拉菜单
        │   ├── XTag.vue               # 标签徽章
        │   ├── XSpinner.vue           # 加载动画
        │   ├── XEmpty.vue             # 空状态占位
        │   └── XConfirm.vue           # 确认对话框
        ├── layout/
        │   ├── SideBar.vue            # 左侧边栏
        │   ├── TopBar.vue             # 顶部导航栏
        │   └── ThemePanel.vue         # 外观设置悬浮面板（精确还原参考图一）
        ├── note/
        │   ├── NoteCard.vue           # 笔记列表卡片
        │   ├── NoteEditor.vue         # 编辑器封装（md-editor-v3 + 工具栏扩展）
        │   ├── NoteViewer.vue         # 只读 Markdown 渲染
        │   ├── BacklinkPanel.vue      # 反向链接面板（右侧折叠区域）
        │   ├── WikiLinkSuggest.vue    # [[双链]] 输入联想弹窗
        │   └── NoteMetaBar.vue        # 字数/创建时间/标签等元信息栏
        ├── category/
        │   ├── CategoryTree.vue       # 左侧分类树（可展开折叠、右键菜单）
        │   └── CategoryItem.vue       # 单个分类节点
        ├── tag/
        │   └── TagCloud.vue           # 标签云
        ├── graph/
        │   ├── KnowledgeGraph.vue     # D3 知识图谱容器
        │   └── GraphMinimap.vue       # 图谱小地图（右下角缩略图）
        ├── ai/
        │   ├── AiPanel.vue            # AI 写作助手浮层面板（右侧抽屉）
        │   ├── AiChatBubble.vue       # 对话气泡（用户/AI区分样式）
        │   ├── AiStreamText.vue       # 流式文字打字机效果渲染
        │   └── AiProviderCard.vue     # AI提供商配置卡片
        ├── stats/
        │   ├── LoginHeatmap.vue       # 登录热力图（ECharts calendar）
        │   ├── OverviewCards.vue      # 首页统计卡片组
        │   └── TrendChart.vue         # 近期笔记趋势折线图
        └── backup/
            ├── BackupExport.vue       # 导出操作区
            └── BackupImport.vue       # 导入操作区（拖拽上传）
```

---

## 四、路由配置

```javascript
// router/index.js
const routes = [
  // 认证页（AuthLayout）
  { path: '/login',    component: LoginView,    meta: { layout: 'auth', title: '登录' } },
  { path: '/register', component: RegisterView, meta: { layout: 'auth', title: '注册' } },

  // 主应用（AppLayout，需要登录）
  {
    path: '/',
    meta: { requiresAuth: true, layout: 'app' },
    children: [
      { path: '',               redirect: '/home' },
      { path: 'home',           component: HomeView,       meta: { title: '首页' } },
      { path: 'notes',          component: NoteListView,   meta: { title: '笔记' } },
      { path: 'notes/new',      component: NoteEditView,   meta: { title: '新建笔记' } },
      { path: 'notes/:id',      component: NoteDetailView, meta: { title: '笔记详情' } },
      { path: 'notes/:id/edit', component: NoteEditView,   meta: { title: '编辑笔记' } },
      { path: 'graph',          component: GraphView,      meta: { title: '知识图谱', layout: 'blank' } },
      { path: 'search',         component: SearchView,     meta: { title: '搜索' } },
      {
        path: 'settings',
        component: SettingsView,
        meta: { title: '设置' },
        children: [
          { path: '',           redirect: 'profile' },
          { path: 'profile',    component: ProfileSettings },
          { path: 'appearance', component: AppearanceSettings },
          { path: 'ai',         component: AiSettings },
          { path: 'backup',     component: BackupSettings },
        ]
      },
    ]
  },

  // 兜底重定向
  { path: '/:pathMatch(.*)*', redirect: '/home' },
]

// 路由守卫：
// - 需要认证的路由，若 token 不存在则跳转 /login
// - 已登录用户访问 /login 或 /register，直接跳转 /home
// - 每次跳转后更新 document.title 为 meta.title + ' · 学迹'
```

---

## 五、整体页面布局规范

### 5.1 AppLayout.vue 布局结构

```
┌──────────────────────────────────────────────────────┐
│  TopBar（高度 56px，position: fixed，top: 0）          │
├─────────────┬────────────────────────────────────────┤
│             │                                        │
│  SideBar    │         <router-view />                │
│ （宽 240px，  │       主内容区（overflow-y: auto）        │
│  可折叠至   │       padding-top: 56px（避开TopBar）    │
│    64px）   │                                        │
│             │                                        │
└─────────────┴────────────────────────────────────────┘
```

CSS 布局实现：

```css
.app-layout {
  display: flex;
  height: 100vh;
  background: var(--bg-primary);
  color: var(--text-primary);
  font-family: var(--font-body);
}

.sidebar {
  width: 240px;
  flex-shrink: 0;
  transition: width var(--transition-slow);
}
.sidebar.collapsed { width: 64px; }

.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.content-area {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}
```

### 5.2 TopBar.vue 内容（参考图二顶栏设计）

- **左侧**：折叠侧边栏按钮（汉堡图标）+ Logo 图标 + 「学迹」文字（`--font-display` 字体，`--accent` 颜色）
- **中间**：全局搜索框（宽 360px，圆角 `--radius-lg`，背景 `--bg-tertiary`，`Ctrl+K` 唤起，点击跳转 `/search`）
- **右侧**：新建笔记按钮（橙色填充，图标+文字）、通知图标、用户头像（圆形，点击弹出下拉菜单含「个人设置」「退出登录」）

### 5.3 SideBar.vue 内容

**顶部**：用户头像（40px圆形）+ 昵称 + 今日笔记数小徽章

**导航菜单**（图标 + 文字，激活态左侧竖条 `--accent` + 背景 `--accent-dim`）：
- 🏠 首页
- 📝 所有笔记
- ⭐ 收藏笔记
- 🗂 分类（点击展开 `CategoryTree.vue`，有下级缩进）
- 🏷 标签
- 🕸 知识图谱
- 🔍 搜索

**底部**（固定在侧边栏底部）：
- ⚙️ 设置
- 🎨 外观（点击弹出 `ThemePanel.vue` 浮层）

### 5.4 ThemePanel.vue（精确还原参考图一）

**触发方式**：点击侧边栏底部「外观」按钮，在按钮右侧弹出，`position: fixed`，`z-index: 1000`。

**面板结构**（宽度 280px，背景 `--bg-secondary`，圆角 `--radius-xl`，`--shadow`）：

```
┌─────────────────────────────┐
│ ✦ 外观设置              [×] │  ← 标题左侧星形图标用 --accent 颜色
├─────────────────────────────┤
│ 明暗模式                     │  ← 小标题，--text-secondary，12px
│  [☀ 明亮]  [☾ 深色]  [⊡ 自动]│  ← 三选一，当前选中（如"自动"）橙色填充
├─────────────────────────────┤
│ 风格主题                     │
│                             │
│  ┌──────────────────────┐   │
│  │[🟠预览块] 温暖人文 [✓]│   │  ← 选中行右侧 ✓，背景 --accent-dim
│  │         经典暖色调...  │   │
│  └──────────────────────┘   │
│  ┌──────────────────────┐   │
│  │[⬛预览块] 极简主义    │   │
│  │         黑白纯粹...   │   │
│  └──────────────────────┘   │
│  ... 暗夜科技 / 自然森林 / 清新海洋  │
├─────────────────────────────┤
│ ✦ 主题会自动同步到所有设备    │  ← 底部提示文字，--text-muted，11px
└─────────────────────────────┘
```

**每个主题行**：左侧 32×32px 圆角色块（用对应主题的 `--bg-secondary` 和 `--accent` 双色渐变），中间文字（名称粗体+描述小字），右侧条件显示 ✓。

**动画**：面板弹出时从左下角以 `scale(0.95) + opacity(0)` 过渡到正常，时长 250ms。

**实现**：
```javascript
// stores/theme.js 管理以下状态
const theme = ref('warm')          // 当前主题 slug
const colorMode = ref('auto')      // 'light' | 'dark' | 'auto'
const panelVisible = ref(false)

// 切换主题时执行
document.documentElement.setAttribute('data-theme', theme.value)

// 切换明暗模式时执行
document.documentElement.classList.toggle('dark', isDark)

// 监听系统偏好
const mq = window.matchMedia('(prefers-color-scheme: dark)')
mq.addEventListener('change', () => { if (colorMode.value === 'auto') applyMode() })

// 持久化
localStorage.setItem('xueji_theme', JSON.stringify({ theme, colorMode }))
```

---

## 六、各页面详细实现规范

### 页面一：HomeView.vue（首页仪表盘，参考图二风格）

**布局**（从上至下，`padding: 28px`）：

**① 欢迎横幅区**
- 左侧：`你好，{nickname} 👋`（`--font-display`，26px，`--text-primary`）
- 副标题：「今天又是充实的一天，继续加油！」（`--text-secondary`，14px）
- 右侧：**AI 助手卡片**（对标图二 `AI Learning Coach` 卡片）
  - 背景：`--accent-dim` + 左侧4px竖条 `--accent`
  - 左侧星形图标（动画：缓慢旋转）+ 「AI 写作助手」标题 + BETA 角标
  - 显示今日 AI 提示语，底部「立即对话」按钮
  - 圆角 `--radius-lg`

**② 统计卡片组（参考图二四卡片布局）**
- 使用 `OverviewCards.vue`，CSS Grid，4列，`gap: 16px`
- 四张卡片内容：笔记总数 / 知识链接数 / 本周新增 / 总字数
- 每卡片结构：
  ```
  [图标（40px圆形背景，--accent-dim内--accent色图标）]
  [大数字（32px，--font-display，--text-primary）]
  [描述（12px，--text-secondary）]
  ```
- hover：`transform: translateY(-3px)`，`box-shadow` 增强

**③ 双栏区域（左6:右4）**
- **左栏**：最近笔记（标题「最近编辑」+ 5条 `NoteCard.vue` 精简版）
- **右栏**：
  - 快速操作（参考图二「快速开始」区块，每项：彩色图标 + 标题 + 描述 + `→` 箭头）
    - 「新建笔记」（链接到 `/notes/new`）
    - 「打开图谱」（链接到 `/graph`）
    - 「导出备份」（调用导出接口）

**④ 登录热力图（完整一行）**
- `LoginHeatmap.vue` 组件，完整显示当年每日数据
- 标题：「学习足迹 · {year}年」，右侧年份切换 `<select>` 下拉
- 底部图例：「少 □□□□□ 多」（5级颜色渐变）

---

### 页面二：NoteListView.vue（笔记列表）

**三栏布局**（左固定 + 中固定 + 右自适应）：

```
[CategoryTree 200px] | [笔记列表 320px] | [笔记预览 剩余]
```

**左栏** `CategoryTree.vue`：
- 顶部「分类」标题 + 「+ 新增」按钮
- 树节点：图标 + 名称 + 笔记数量徽章，有子节点时显示展开箭头
- 右键菜单：重命名、删除、新增子分类
- 点击分类过滤右侧列表

**中栏**（笔记列表）：
- 顶部：过滤/排序工具栏（搜索框 + 排序下拉 + 视图切换列表/网格）
- 笔记列表（`NoteCard.vue`，`overflow-y: auto`）
- 点击笔记：右侧预览区更新（不跳转路由，同页展示）

**右栏**（预览区）：
- 顶部操作栏：「编辑」「删除」「导出」按钮
- 笔记标题（24px）、元信息行（分类 / 字数 / 创建时间）
- 标签列表（`XTag.vue`，可点击过滤）
- `NoteViewer.vue` Markdown 只读渲染
- 底部折叠面板 `BacklinkPanel.vue`：
  - 标题「引用此笔记的 ({count})」，点击展开
  - 每条显示来源笔记标题（可点击跳转）

---

### 页面三：NoteEditView.vue（笔记编辑）

**布局**（`height: 100vh`，编辑器占满空间）：

**顶部工具栏（56px，`--bg-secondary`，`border-bottom: 1px solid --border`）**：
- 左侧：`←` 返回按钮，笔记标题输入框（inline，`font-size: 20px`，`--font-display`，`border: none`，placeholder 「无标题...」）
- 右侧：
  - 分类下拉选择器
  - 标签输入（可多选，输入自动补全已有标签，Enter 新建）
  - 保存状态指示（「⊙ 保存中...」/ 「✓ 已保存」，颜色 `--text-muted`）
  - AI助手按钮（标注快捷键）
  - 「发布/草稿」切换按钮

**编辑器区域（`flex: 1`，`overflow: hidden`）**：
- 使用 `md-editor-v3`，`preview-theme="github"`，样式覆盖（通过 CSS 变量注入使其匹配当前主题）
- 编辑器实例配置：
  ```javascript
  const editorConfig = {
    toolbarsExclude: [],   // 保留全部工具栏
    previewOnly: false,
    theme: isDark ? 'dark' : 'light',  // 跟随主题
    language: 'zh-CN',
  }
  ```
- **`[[双链]]` 联想**：通过 `onInput` 事件监听，检测到 `[[` 时显示 `WikiLinkSuggest.vue`

**右侧信息抽屉（宽 240px，可折叠，`--bg-secondary`）**：
- 字数 / 行数 / 预计阅读时长（自动计算）
- 「正向链接」列表（本文引用的笔记）
- `BacklinkPanel.vue` 反向链接

**AI 写作面板（`AiPanel.vue`，右侧抽屉，宽 360px）**：

触发方式：快捷键 `Ctrl+Space` 或点击工具栏 AI 按钮。

面板结构：
```
[功能选项卡]：自由对话 | 续写 | 润色 | 扩展 | 生成摘要
─────────────────────────────────────────
[对话历史区域，overflow-y: auto]
  AiChatBubble（user）
  AiChatBubble（assistant，支持流式打字机 AiStreamText）
─────────────────────────────────────────
[底部输入区]
  [文本框（多行，Shift+Enter换行，Enter发送）]  [↑发送]
```

AI 模式说明：
- **续写模式**：自动截取光标前500字符作为上下文，发送 `POST /api/ai/continue`
- **润色模式**：需先在编辑器中选中文本，将选中文本填入上下文，发送 `POST /api/ai/polish`
- **扩展模式**：选中文本 → 发送 `POST /api/ai/expand`，AI 扩展知识点
- **生成摘要**：直接调用 `POST /api/ai/summarize/{noteId}`，完成后刷新笔记数据

---

### 页面四：GraphView.vue（知识图谱，全屏）

使用 `BlankLayout`，无顶栏侧边栏，完全沉浸式。

**`KnowledgeGraph.vue` 实现规范**：

```javascript
// composables/useNoteGraph.js
// 1. 获取数据：GET /api/notes/graph → { nodes: [], edges: [] }
// 2. 初始化 D3 Force Simulation：
const simulation = d3.forceSimulation(nodes)
  .force('link', d3.forceLink(edges).id(d => d.id).distance(80))
  .force('charge', d3.forceManyBody().strength(-150))
  .force('center', d3.forceCenter(width/2, height/2))
  .force('collide', d3.forceCollide().radius(d => nodeRadius(d) + 4))

// 3. 渲染到 <canvas>（性能优于 SVG）
// 节点半径：Math.min(6 + d.weight * 2, 24)
// 节点颜色：按 categoryId 分组着色（从 --accent 派生的色盘）
// 边：透明度 0.25 的细线

// 4. 交互：
// d3.drag() 支持节点拖拽
// d3.zoom() 支持滚轮缩放 + 平移
// canvas.addEventListener('click', ...) 检测点击命中的节点
// canvas.addEventListener('mousemove', ...) 显示 hover tooltip
```

**右上角控制浮层**：
- 搜索框（输入标题，高亮对应节点并居中显示）
- 缩放重置按钮
- 分类过滤多选（按分类颜色标记）

**右侧笔记预览抽屉**（点击节点时弹出，宽 320px）：
- 笔记标题 + 摘要
- 正向链接列表 + 反向链接列表（可点击跳转）
- 「打开笔记」按钮（跳转到编辑页）

**右下角小地图**（`GraphMinimap.vue`，100px × 80px）：
- 用 `<canvas>` 渲染全局缩略图
- 视口范围用半透明矩形框标出

---

### 页面五：SearchView.vue（全文搜索）

- 顶部：大搜索框（全宽，`font-size: 20px`，页面加载自动聚焦，`Esc` 返回上一页）
- 搜索词高亮：`<mark>` 包裹，`background: --accent-dim`，`color: --accent`
- 结果列表（每条）：标题（高亮）+ 摘要片段（高亮）+ 分类 + 标签 + 时间
- 左侧过滤侧边栏：按分类 / 标签 / 时间范围过滤
- 无结果：`XEmpty.vue` 展示

---

### 页面六：SettingsView.vue（设置页）

**布局**：左侧导航 200px + 右侧内容区。

**左侧导航项**：个人信息 / 外观设置 / AI 配置 / 备份管理

#### AppearanceSettings.vue

与 `ThemePanel.vue` 内容一致，但以完整页面展示，主题预览块更大（64px × 48px），含更详细说明。

#### AiSettings.vue

**顶部**：已配置的提供商卡片列表（`AiProviderCard.vue`），显示：
- 提供商 Logo / 名称
- 当前使用模型
- API Key 脱敏展示（`sk-a****cde`）
- 默认标签（绿色徽章）
- 右上角「⋯」菜单（设为默认 / 编辑 / 测试连接 / 删除）

**「+ 新增提供商」按钮** → 弹出 `XModal`（两步流程）：

**第一步：选择提供商**
- 展示四大预设模板卡片（DeepSeek / Gemini / OpenAI / Claude）
- 每卡片：Logo + 名称 + 官方文档链接 + 简介
- 最后一项：「自定义」（手动输入任意 baseUrl）

**第二步：填写配置**
- 别名（选填，默认为提供商名）
- API Base URL（预填模板默认值，可修改）
- API Key（密码输入框，眼睛图标切换明文）
- 模型（下拉选择模板提供的常用模型列表，也可手动输入）
- 底部：「测试连接」按钮（点击后原地显示延迟 ms 或错误原因）

**AI 快捷键配置**：
- 标题「调用 AI 的快捷键」，输入框显示当前键（如 `Ctrl+Space`）
- 点击输入框进入录制模式，按下组合键自动填入，再点击「保存」

#### BackupSettings.vue

**导出区**：
- 「导出全部备份（.xueji）」按钮（调用 `GET /api/backup/export`，触发浏览器下载）
- 「仅导出 Markdown ZIP」按钮（调用 `GET /api/backup/export/markdown`）
- 最近5条备份记录表格（文件名 / 大小 / 笔记数 / 时间）

**导入区**：
- 虚线边框拖拽区域（`drag-over` 时边框变 `--accent` 色，背景 `--accent-dim`）
- 支持点击选择 `.xueji` 文件
- 选择文件后：显示文件名、大小、manifest 中的笔记数量预览
- 「确认导入」按钮 → 显示进度 → 结果统计（`导入 X 篇，跳过 Y 篇，失败 Z 篇`）

---

## 七、关键组件实现规范

### NoteCard.vue

```vue
<!-- Props: note（笔记对象）, size（'full'|'compact'）, active（是否选中） -->

<!-- 完整版（用于笔记列表中栏）：标题 + 摘要（2行截断）+ 底部元信息 -->
<!-- 精简版（用于首页最近笔记）：标题 + 时间 + 分类 -->

<!-- 样式规范 -->
<!-- 背景：--bg-card，border: 1px solid --border，border-radius: --radius-md -->
<!-- hover：background: --bg-tertiary，transform: none -->
<!-- 选中态：border-left: 3px solid --accent，background: --accent-dim -->
<!-- 过渡：all var(--transition-fast) -->
```

### AiStreamText.vue（流式打字机效果）

```vue
<!-- Props: text（完整文本），streaming（是否还在流式输出中）-->
<!-- 实现：监听 text 变化，维护 displayText ref -->
<!-- 每次 text 更新时，将新增的字符逐个 append（每30ms一字符）-->
<!-- streaming 为 false 时直接显示完整 text（已完成）-->
<!-- 末尾显示光标闪烁（CSS animation）-->
```

### WikiLinkSuggest.vue（双链联想弹窗）

```javascript
// NoteEditor.vue 中的触发逻辑
watch(editorContent, (val) => {
  const match = val.match(/\[\[([^\]]{0,30})$/)
  if (match) {
    showSuggest.value = true
    suggestKeyword.value = match[1]
    // 通过 editor DOM 获取光标位置，定位弹窗
    positionSuggest()
  } else {
    showSuggest.value = false
  }
})

// WikiLinkSuggest.vue
// Props: keyword（搜索词）, position（{top, left}）
// 监听 keyword，防抖200ms后请求 GET /api/notes?keyword=xx&pageSize=8
// 键盘交互：上下键移动选中，Enter 插入 [[标题]]，Esc 关闭
// 每条建议显示：标题 + 所属分类（小字）
// 最多显示8条
```

### KnowledgeGraph.vue（D3图谱）

```javascript
// composables/useNoteGraph.js 完整实现

export function useNoteGraph(canvasRef) {
  const nodes = ref([])
  const edges = ref([])

  // 获取数据
  async function loadGraph() {
    const data = await getGraphData()
    nodes.value = data.nodes
    edges.value = data.edges
  }

  // 颜色映射：按 categoryId 分配颜色
  const colorScale = d3.scaleOrdinal(d3.schemeTableau10)

  // 渲染函数（每帧调用）
  function render(ctx, transform) {
    ctx.clearRect(0, 0, width, height)
    // 绘制边
    edges.value.forEach(e => {
      ctx.beginPath()
      ctx.strokeStyle = 'rgba(255,255,255,0.15)'
      ctx.lineWidth = 1
      ctx.moveTo(e.source.x, e.source.y)
      ctx.lineTo(e.target.x, e.target.y)
      ctx.stroke()
    })
    // 绘制节点
    nodes.value.forEach(n => {
      const r = Math.min(6 + (n.weight || 0) * 2, 24)
      ctx.beginPath()
      ctx.fillStyle = colorScale(n.categoryId)
      ctx.arc(n.x, n.y, r, 0, Math.PI * 2)
      ctx.fill()
    })
  }

  return { nodes, edges, loadGraph }
}
```

---

## 八、全局快捷键规范（useKeyboard.js）

| 快捷键 | 功能 |
|--------|------|
| `Ctrl + K` | 唤起全局搜索框（TopBar 搜索框聚焦） |
| `Ctrl + N` | 新建笔记（跳转 `/notes/new`） |
| `Ctrl + Space` | 唤起 AI 写作面板（编辑页内，可在设置中自定义） |
| `Ctrl + S` | 手动保存当前笔记（编辑页内） |
| `Ctrl + /` | 显示快捷键帮助面板（`XModal`） |
| `Esc` | 关闭当前模态框 / 关闭 AI 面板 / 关闭搜索 |
| `[[` | 编辑器中触发双链联想（编辑器内部监听） |

```javascript
// composables/useKeyboard.js
export function useKeyboard() {
  onMounted(() => {
    document.addEventListener('keydown', handler)
  })
  onUnmounted(() => {
    document.removeEventListener('keydown', handler)
  })

  function handler(e) {
    const ctrl = e.ctrlKey || e.metaKey
    if (ctrl && e.key === 'k') { e.preventDefault(); openSearch() }
    if (ctrl && e.key === 'n') { e.preventDefault(); router.push('/notes/new') }
    // AI快捷键从 stores/theme.js 读取用户配置
    if (matchesAiShortcut(e)) { e.preventDefault(); toggleAiPanel() }
  }
}
```

---

## 九、Axios 请求封装规范

```javascript
// api/request.js
import axios from 'axios'
import { useAuthStore } from '@/stores/auth'

const request = axios.create({
  baseURL: 'http://localhost:8080',
  timeout: 15000,
})

// 请求拦截器：注入 JWT Token
request.interceptors.request.use(config => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

// 响应拦截器
request.interceptors.response.use(
  res => {
    if (res.data.code === 200) return res.data.data
    return Promise.reject(new Error(res.data.message))
  },
  err => {
    if (err.response?.status === 401) {
      useAuthStore().logout()
      router.push('/login')
      showToast('登录已过期，请重新登录', 'error')
    } else {
      showToast(err.message || '请求失败', 'error')
    }
    return Promise.reject(err)
  }
)

export default request

// ===== SSE 流式封装（AI 接口专用）=====
// api/ai.js
export function streamRequest(url, payload, onChunk, onDone, onError) {
  const auth = useAuthStore()
  const ctrl = new AbortController()

  fetch(`http://localhost:8080${url}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${auth.token}`
    },
    body: JSON.stringify(payload),
    signal: ctrl.signal
  }).then(async res => {
    if (!res.ok) { onError(new Error(`HTTP ${res.status}`)); return }
    const reader = res.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    while (true) {
      const { done, value } = await reader.read()
      if (done) { onDone(); break }
      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop()
      for (const line of lines) {
        if (line.startsWith('data: ') && line !== 'data: [DONE]') {
          try {
            const json = JSON.parse(line.slice(6))
            const content = json.choices?.[0]?.delta?.content
            if (content) onChunk(content)
          } catch {}
        }
      }
    }
  }).catch(err => {
    if (err.name !== 'AbortError') onError(err)
  })

  return () => ctrl.abort()  // 返回取消函数
}
```

---

## 十、Pinia Store 规范

### stores/auth.js

```javascript
export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('xueji_token') || '')
  const userInfo = ref(null)
  const isLoggedIn = computed(() => !!token.value)

  async function login(dto) {
    const data = await authApi.login(dto)
    token.value = data.token
    userInfo.value = data.userInfo
    localStorage.setItem('xueji_token', data.token)
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('xueji_token')
    router.push('/login')
  }

  async function init() {
    // App 启动时调用：若 token 存在则验证有效性
    if (token.value) {
      try { userInfo.value = await userApi.getInfo() }
      catch { logout() }
    }
  }

  return { token, userInfo, isLoggedIn, login, logout, init }
})
```

### stores/theme.js

```javascript
export const useThemeStore = defineStore('theme', () => {
  const STORAGE_KEY = 'xueji_theme'
  const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}')

  const theme = ref(saved.theme || 'warm')
  const colorMode = ref(saved.colorMode || 'auto')
  const panelVisible = ref(false)

  function applyTheme() {
    document.documentElement.setAttribute('data-theme', theme.value)
  }

  function applyColorMode() {
    const isDark = colorMode.value === 'dark' ||
      (colorMode.value === 'auto' && matchMedia('(prefers-color-scheme: dark)').matches)
    document.documentElement.classList.toggle('dark', isDark)
  }

  function setTheme(slug) {
    theme.value = slug
    applyTheme()
    persist()
  }

  function setColorMode(mode) {
    colorMode.value = mode
    applyColorMode()
    persist()
  }

  function persist() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ theme: theme.value, colorMode: colorMode.value }))
  }

  // 初始化时应用
  applyTheme()
  applyColorMode()

  // 监听系统颜色偏好
  matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
    if (colorMode.value === 'auto') applyColorMode()
  })

  return { theme, colorMode, panelVisible, setTheme, setColorMode }
})
```

### stores/note.js

```javascript
// state: list, total, currentNote, loading, searchResults
// actions:
//   fetchList(params)    → GET /api/notes，更新 list 和 total
//   fetchById(id)        → GET /api/notes/{id}，更新 currentNote
//   createNote(dto)      → POST /api/notes，返回新建笔记
//   updateNote(id, dto)  → PUT /api/notes/{id}，更新 currentNote
//   deleteNote(id)       → DELETE /api/notes/{id}，从 list 中移除
//   searchNotes(keyword) → GET /api/notes/search，更新 searchResults

// useAutoSave.js：
// watch(currentNote.content + currentNote.title, debounce(3000, () => {
//   updateNote(currentNote.id, payload)
//   saveStatus.value = 'saving' → 'saved'
// }))
```

---

## 十一、vite.config.js 配置

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { fileURLToPath } from 'url'

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({
      imports: ['vue', 'vue-router', 'pinia'],
      dts: 'src/auto-imports.d.ts'
    }),
    Components({
      dts: 'src/components.d.ts'
    }),
  ],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      }
    }
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          'd3': ['d3'],
          'echarts': ['echarts'],
          'md-editor': ['md-editor-v3'],
        }
      }
    }
  }
})
```

---

## 十二、完整 API 对接清单

| 前端页面/组件 | HTTP Method + Path | 说明 |
|-------------|-------------------|------|
| LoginView | POST /api/auth/login | 登录，存 token |
| RegisterView | POST /api/auth/register | 注册 |
| App.vue 初始化 | GET /api/user/info | 验证 token，加载用户信息 |
| HomeView | GET /api/statistics/overview | 统计卡片数据 |
| LoginHeatmap | GET /api/statistics/heatmap?year=xx | 热力图数据 |
| TrendChart | GET /api/statistics/trend?days=30 | 趋势折线图 |
| NoteListView | GET /api/notes | 笔记分页列表 |
| NoteListView | DELETE /api/notes/{id} | 删除笔记 |
| NoteEditView | POST /api/notes | 新建笔记 |
| NoteEditView | PUT /api/notes/{id} | 更新笔记（自动保存） |
| NoteDetailView | GET /api/notes/{id} | 笔记详情 |
| NoteDetailView | PUT /api/notes/{id}/star | 切换收藏 |
| BacklinkPanel | GET /api/notes/{id}/backlinks | 反向链接 |
| WikiLinkSuggest | GET /api/notes?keyword=xx&pageSize=8 | 双链联想搜索 |
| GraphView | GET /api/notes/graph | 图谱节点+边 |
| SearchView | GET /api/notes/search?keyword=xx | 全文搜索 |
| CategoryTree | GET /api/categories/tree | 分类树 |
| CategoryTree | POST /api/categories | 新建分类 |
| CategoryTree | PUT /api/categories/{id} | 更新分类 |
| CategoryTree | DELETE /api/categories/{id} | 删除分类 |
| TagCloud | GET /api/tags/cloud | 标签云数据 |
| AiPanel | POST /api/ai/chat（SSE） | AI对话流式 |
| AiPanel | POST /api/ai/continue（SSE） | AI续写 |
| AiPanel | POST /api/ai/polish（SSE） | AI润色 |
| AiPanel | POST /api/ai/summarize/{id} | 生成摘要 |
| AiSettings | GET /api/ai/providers/templates | 提供商预设模板 |
| AiSettings | GET /api/ai/providers/configs | 用户配置列表 |
| AiSettings | POST /api/ai/providers/configs | 新增配置 |
| AiSettings | PUT /api/ai/providers/configs/{id} | 更新配置 |
| AiSettings | DELETE /api/ai/providers/configs/{id} | 删除配置 |
| AiSettings | PUT /api/ai/providers/configs/{id}/default | 设为默认 |
| AiSettings | POST /api/ai/providers/configs/{id}/test | 测试连接 |
| BackupSettings | GET /api/backup/export | 下载.xueji备份文件 |
| BackupSettings | GET /api/backup/export/markdown | 下载Markdown ZIP |
| BackupSettings | POST /api/backup/import | 上传导入备份 |
| BackupSettings | GET /api/backup/records | 备份历史记录 |
| ProfileSettings | PUT /api/user/info | 更新个人信息 |
| ProfileSettings | PUT /api/user/password | 修改密码 |
| AiSettings快捷键 | PUT /api/user/ai-shortcut | 保存AI快捷键配置 |

---

## 十三、启动验证清单

- [ ] `npm install` 无报错，`npm run dev` 启动成功，访问 `http://localhost:5173`
- [ ] 未登录访问 `/home` 自动跳转 `/login`
- [ ] 登录/注册页面正常，提交后跳转首页
- [ ] 首页统计卡片、最近笔记从接口加载正确
- [ ] 热力图显示当年数据，颜色深浅按登录次数渐变
- [ ] 切换5套主题：页面颜色立即变化，刷新后主题保持
- [ ] `ThemePanel.vue` 外观与参考图一一致（面板弹出位置、各主题色块预览、选中对勾）
- [ ] 明暗模式切换，「自动」跟随系统
- [ ] 新建笔记页：编辑器正常，输入 `[[` 触发双链联想弹窗，选择后插入正确语法
- [ ] 编辑内容3秒后自动保存，顶栏显示「已保存」
- [ ] `Ctrl+Space` 唤起 AI 面板，SSE 流式打字机效果正常显示
- [ ] 知识图谱页：节点和边渲染正常，拖拽/缩放正常，点击节点弹出预览
- [ ] 搜索页：关键词高亮正确
- [ ] 设置 → AI配置：选模板新增配置，测试连接，设为默认
- [ ] 设置 → 备份：导出 `.xueji`，拖拽导入，结果统计显示正确

---

> **执行说明**：请严格按照本 Plan 完整实现所有组件和页面，**不使用任何第三方 UI 组件库**，所有交互组件需自行实现。设计风格必须严格遵循 Design Tokens 中的 CSS 变量系统，默认使用「温暖人文」主题（深色暖棕底色 + 橙色主题色）。`ThemePanel.vue` 必须精确还原参考图一的外观设置浮层面板。首页布局和整体暗色风格必须参照参考图二（WordNest）的设计语言实现：深色底、橙色点缀、圆角卡片、温暖舒适的视觉氛围。
