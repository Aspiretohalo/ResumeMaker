# ResumeMaker 前端

基于 Vue3 + Element Plus 的简历制作器前端项目，支持响应式布局（手机 + 平板 + 桌面）。

## 技术栈

| 类别 | 技术 | 版本 |
|------|------|------|
| 框架 | Vue 3（Composition API） | 3.4+ |
| 构建 | Vite | 5.4+ |
| 路由 | Vue Router | 4.3+ |
| 状态管理 | Vuex | 4.1+ |
| HTTP | Axios | 1.7+ |
| UI | Element Plus | 2.7+ |
| 截图 | html2canvas | 1.4+ |
| 包管理 | pnpm | - |

## 项目结构

```
src/
├── main.js                                    # 入口：挂载 ElementPlus、Vuex、Router、图标
├── App.vue                                    # 根组件 <router-view />
│
├── api/                                        # ========== 接口层（解耦） ==========
│   ├── auth.js                                # 登录、注册、获取用户信息
│   ├── template.js                            # 模板 CRUD + 模块操作
│   ├── resume.js                              # 简历 CRUD + 复制 + 导出 + 模块操作
│   ├── parse.js                               # 上传解析、查询结果、导入
│   └── admin.js                               # 管理端：模板发布、用户管理、任务查看
│
├── utils/                                      # ========== 工具层 ==========
│   ├── request.js                             # Axios 统一封装（Token注入、错误码处理、401跳转）
│   └── download.js                            # Blob 文件下载工具
│
├── store/                                      # ========== 状态管理 ==========
│   ├── index.js                               # Vuex 入口（注册 user、editor 模块）
│   └── modules/
│       ├── user.js                            # 用户状态（token、userInfo、登录/登出）
│       └── editor.js                          # 编辑器状态（简历数据、模块列表、选中、脏标记、自动保存）
│
├── router/
│   └── index.js                               # 路由配置 + 导航守卫（未登录跳转）
│
├── styles/
│   └── index.css                              # 全局样式、CSS变量、响应式断点
│
├── views/                                      # ========== 页面视图 ==========
│   ├── LoginView.vue                          # 登录页
│   ├── RegisterView.vue                       # 注册页（含表单校验）
│   ├── HomeView.vue                           # 首页 - 我的简历列表（卡片网格、CRUD操作、分页）
│   ├── TemplateView.vue                       # 模板中心（网格浏览、预览、选用创建简历）
│   ├── ParseView.vue                          # 上传解析（拖拽上传、状态轮询、结果预览、导入）
│   │
│   ├── layout/
│   │   └── LayoutView.vue                     # 全局布局（顶部导航 + 内容区，含管理后台入口）
│   │
│   ├── editor/                                 # ========== 简历编辑器（核心） ==========
│   │   ├── EditorView.vue                     # 编辑器主容器（三栏布局、工具栏、自动保存、导出）
│   │   ├── ModuleList.vue                     # 左栏 - 模块列表（添加/删除/拖拽排序）
│   │   ├── ResumeCanvas.vue                   # 中栏 - A4画布（分页排版引擎，794×1123px）
│   │   ├── PropertyEditor.vue                 # 右栏 - 属性编辑面板（按模块类型动态表单）
│   │   └── modules/                           # 模块渲染组件
│   │       ├── BasicModule.vue                # 基本信息（姓名、电话、邮箱、简介）
│   │       ├── WorkModule.vue                 # 工作经历（公司、职位、时间、描述）
│   │       ├── ProjectModule.vue              # 项目经历
│   │       ├── EducationModule.vue            # 教育经历
│   │       └── SkillModule.vue                # 专业技能
│   │
│   └── admin/                                  # ========== 管理后台 ==========
│       ├── AdminLayout.vue                    # 管理端布局（侧边栏导航）
│       ├── TemplateManage.vue                 # 模板管理（表格、发布/下架/删除）
│       ├── UserManage.vue                     # 用户管理（表格、禁用）
│       └── ParseTaskManage.vue                # 解析任务管理（表格、查看结果）

vite.config.js                                  # Vite 配置（@别名、/api 代理到后端）
```

## 路由结构

```
/login                  → LoginView              （公开）
/register               → RegisterView           （公开）
/                       → LayoutView
  ├── /                 → HomeView               （我的简历）
  ├── /templates        → TemplateView           （模板中心）
  ├── /editor/:id       → EditorView             （简历编辑器）
  └── /parse            → ParseView              （上传解析）
/admin                  → AdminLayout             （需 ADMIN 角色）
  ├── /admin/templates  → TemplateManage
  ├── /admin/users      → UserManage
  └── /admin/parse-tasks → ParseTaskManage
```

## 核心功能

### 简历编辑器（三栏布局）
```
┌──────────┬─────────────────────┬──────────┐
│  模块列表  │      A4 画布        │ 属性编辑  │
│  250px   │  794×1123px 分页渲染  │  300px   │
│          │  支持多页 + 页码      │  动态表单  │
│  添加模块  │                     │          │
│  拖拽排序  │  点击模块选中编辑     │  实时预览  │
└──────────┴─────────────────────┴──────────┘
```

- **分页引擎**：根据模块高度累加，超出 A4 内容高度（1043px）自动分页
- **JSON Schema 驱动**：模块渲染由 moduleType 决定，非富文本
- **自动保存**：编辑后 3 秒防抖自动调保存接口
- **移动端适配**：手机端切换为底部 Tab 模式

### 响应式适配
| 设备 | 断点 | 布局 |
|------|------|------|
| 手机 | < 768px | 单列、底部Tab切换、A4缩放0.4x |
| 平板 | 768-1024px | 折叠侧栏、A4缩放0.6x |
| 桌面 | > 1024px | 三栏完整布局 |

### Axios 封装
- 统一 Token 注入（`Authorization: Bearer xxx`）
- 响应码 `code !== 0` 自动提示错误
- `code: 40100/40101` 自动清除登录态跳转登录页
- 所有接口按模块拆分到 `api/` 目录

## 统一接口响应格式

与后端约定：
```json
{
  "code": 0,          // 0=成功
  "data": {},         // 业务数据（axios拦截器直接返回此字段）
  "message": "ok"
}
```

## 启动

```bash
# 安装依赖
pnpm install

# 开发模式（代理 /api → http://localhost:8080）
pnpm dev

# 构建生产版本
pnpm build
```

## 导出功能

| 格式 | 实现方式 |
|------|---------|
| PDF | 调后端 `/export/pdf/{id}` 接口，Blob 下载 |
| Word | 调后端 `/export/docx/{id}` 接口，Blob 下载 |
| 图片 | 前端 html2canvas 截取 A4 画布，下载 PNG |

## 本次修改记录

### 1. Glassmorphism 全局样式

- 全局引入毛玻璃风格（backdrop-filter blur + 半透明背景 + 柔和阴影）
- 覆盖 Element Plus 默认主题：按钮渐变、卡片/对话框/下拉菜单毛玻璃化
- 修复主色按钮蓝底蓝字不可见问题，排除 text/link/plain 变体：`.el-button--primary:not(.is-text):not(.is-link):not(.is-plain)`

**涉及文件：**
- `styles/index.css` — CSS 变量（--glass-bg, --glass-blur, --primary-gradient 等）+ Element Plus 覆盖
- `LoginView.vue` / `RegisterView.vue` — 毛玻璃登录卡片 + 渐变背景 + fadeInUp 动画
- `LayoutView.vue` — 毛玻璃粘性顶栏 + 渐变 Logo + 胶囊导航
- `HomeView.vue` — 毛玻璃卡片 + hover 浮起效果
- `EditorView.vue` — 工具栏/侧栏毛玻璃化

### 2. A4 画布分页引擎重写

- 从简单高度累加改为真实 DOM 测量分页
- 隐藏测量容器渲染所有模块，通过 `ResizeObserver` 实时采集内容高度
- 行级边缘采集：遍历 DOM 树，对多行文本元素按 `lineHeight` 计算每行 Y 坐标
- 自动分页 `autoSnap()` 在 A4 内容区高度内找最近行边缘断开
- 每页通过 `overflow: hidden` + `marginTop` 偏移实现内容裁剪，断点以下留白

**涉及文件：**
- `ResumeCanvas.vue` — `collect()` / `snap()` / `autoSnap()` / `pages` computed 全部重写

### 3. 可拖拽手动分页断点

- 画布左侧新增分页拖拽区（break-dock），用户可将分页标记拖入画布
- 基于 HTML5 Drag & Drop API，drop 时将屏幕坐标转换为内容绝对 Y 坐标
- 自动吸附到最近行边缘（5px 阈值），避免文字被截断
- 断点处显示红色标记线，点击 ✕ 可移除
- 用户断点优先于自动分页，断点后内容推到下一页

**涉及文件：**
- `ResumeCanvas.vue` — `onBreakDragStart()` / `onDragOver()` / `onDrop()` / `userBreaks` / `removeBreak()`

### 4. 简历模块组件（按 resume.md 规范）

- `BasicModule.vue` — 磁贴布局，姓名 26px 视觉锚点，联系方式 `|` 分隔横排
- `WorkModule.vue` / `ProjectModule.vue` / `EducationModule.vue` — 左右对齐（名称左 / 时间右），1px 引导线，12px 组间距
- `SkillModule.vue` — disc 列表 + 18px 缩进

### 5. 前后端接口对齐修复

| 问题 | 修复 |
|------|------|
| 管理端 API 404 | `admin.js` 路径修正：`/admin/templates` → `/template/list` 等 |
| 保存模块 404 | `resume.js`：`/module` → `/modules` |
| 导出 404 | `resume.js`：`/resume/{id}/export/pdf` → `/export/pdf/{id}` |
| 字段名不匹配 | `ModuleList.vue`：`sortOrder` → `orderIndex` |
| 模板管理字段 | `TemplateManage.vue`：`row.published` → `row.isSystem` |

**涉及文件：**
- `api/admin.js` / `api/resume.js` — 接口路径修正
- `ModuleList.vue` / `admin/TemplateManage.vue` — 字段名修正

### 6. 解析结果渲染修复

- `ParseView.vue` 新增 `parsedModules` computed，将后端返回的扁平 `resultJson` 转换为模块数组用于页面渲染
