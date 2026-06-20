# ResumeMaker

ResumeMaker 是一个前后端分离的在线简历制作器，提供模板选用、模块化编辑、A4 自动分页、简历导入解析、PDF/Word/图片导出及后台管理能力。

项目采用 Vue 3 + Spring Boot 3 构建。PDF 由受限的服务端 Chromium 根据编辑器实际 DOM 和 CSS 生成，保留可复制文字与可点击链接，并通过单实例有界队列限制小规格服务器上的资源占用。

## 功能特性

- 模板中心：系统模板和个人模板管理
- 可视化编辑器：基本信息、教育经历、工作经历、项目经历、专业技能、个人优势
- A4 排版：自动分页、手动分页断点、缩放预览和实时样式调整
- 自动保存：编辑后防抖保存模块内容及样式配置
- 简历解析：上传 PDF/DOCX，使用 AI 或规则引擎转换为结构化简历
- 多格式导出：原生 PDF、Word 和 PNG
- 用户系统：JWT 登录认证、角色权限和接口限流
- 管理后台：模板发布、用户管理和解析任务管理
- 响应式界面：支持桌面、平板和移动端

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 前端 | Vue 3、Vite、Vue Router、Vuex、Element Plus、Tiptap、Axios |
| 后端 | Java 21、Spring Boot 3.2、MyBatis-Plus、MySQL、Redis |
| AI | LangChain4j、OpenAI 兼容接口、DashScope/Qdrant |
| 文件 | 腾讯云 COS、Apache PDFBox、Apache POI |
| PDF 导出 | Playwright Java、常驻 Chromium、有界单线程渲染队列 |
| 部署 | Docker、pnpm、Maven |

## 系统架构

```mermaid
flowchart LR
    U["浏览器 / Vue 编辑器"] -->|REST + JWT| A["Spring Boot API"]
    A --> DB[(MySQL)]
    A --> R[(Redis)]
    A --> COS["对象存储"]
    A --> AI["LLM / Qdrant"]
    U -->|"实际 DOM + CSS"| A
    A --> Q["有界 PDF 队列"]
    Q --> C["常驻 Chromium"]
    C -->|"原生 PDF Blob"| U
```

PDF 导出不会把简历截图后嵌入 PDF。编辑器先收集当前分页 DOM 与生效 CSS，并内嵌图片资源；后端关闭 JavaScript 和外部网络访问后调用 Chromium `printToPDF`。生成文件中的文字可以选择和复制，HTML 链接会保留为 PDF 链接注释。

## 项目结构

```text
ResumeMaker/
├── ResumeMaker-frontend/       # Vue 3 前端
│   ├── src/api/                # API 封装
│   ├── src/store/              # Vuex 状态
│   ├── src/views/editor/       # A4 编辑器及简历模块
│   └── src/views/admin/        # 管理后台
├── ResumeMaker-backend/        # Spring Boot 后端
│   ├── src/main/java/.../core/ # 认证、配置、异常及通用能力
│   ├── src/main/java/.../resume/ # 简历业务
│   ├── src/main/resources/     # 配置、字体和 MyBatis XML
│   └── sql/                    # 初始化及模板 SQL
├── README.md
├── AGENT.md
└── .gitignore
```

子项目的详细说明见 [前端文档](ResumeMaker-frontend/README.md) 和 [后端文档](ResumeMaker-backend/README.md)。

## 环境要求

- Node.js 18+
- pnpm 8+
- JDK 21
- Maven 3.9+
- MySQL 8+
- Redis（可选功能依赖）
- Chrome、Edge 或 Playwright Chromium（PDF 导出）
- Docker 20.10+（生产部署推荐）

## 快速开始

### 1. 初始化数据库

创建 `resume_maker` 数据库，然后执行：

```bash
mysql -u root -p resume_maker < ResumeMaker-backend/sql/init.sql
```

如需手动写入预设模板，可继续执行 `ResumeMaker-backend/sql/preset_template.sql`。

### 2. 配置后端

不要直接在受版本控制的配置中填写真实密钥。建议通过环境变量或本地配置覆盖下列项目：

| 环境变量 | 用途 |
| --- | --- |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | MySQL 地址、账号和密码 |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` | Redis 连接信息 |
| `JWT_SECRET` | JWT 签名密钥，必须使用至少 32 字节的随机值 |
| `COS_ACCESS_KEY` / `COS_SECRET_KEY` / `COS_BUCKET` | 对象存储 |
| `COS_REGION` | 对象存储地域 |
| `AI_BASE_URL` / `AI_API_KEY` / `AI_CHAT_MODEL` | 简历 AI 解析 |
| `AI_EMBEDDING_BASE_URL` / `AI_EMBEDDING_API_KEY` | 向量模型 |
| `PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH` | 可选，指定 Chrome/Chromium 路径 |

仓库配置中的 `xxx` 全部是占位值，启动前必须通过环境变量或本地未跟踪的 `application-local.yml` 填写。不要将真实值直接提交到 `application-dev.yml` 或 `application-prod.yml`。

### 3. 启动后端

```bash
cd ResumeMaker-backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

开发配置默认端口为 `8080`，生产配置默认端口为 `8102`，统一接口前缀为 `/api`。

### 4. 启动前端

```bash
cd ResumeMaker-frontend
pnpm install
pnpm dev
```

Vite 开发服务器会将 `/api` 代理到 `http://localhost:8102`。若使用默认开发后端端口 `8080`，请同步调整 `ResumeMaker-frontend/vite.config.js`，或让后端监听 `8102`。

### 5. 构建

```bash
cd ResumeMaker-frontend
pnpm build

cd ../ResumeMaker-backend
mvn clean package -DskipTests
```

## Docker 部署

后端镜像基于 Playwright Java 官方镜像，已包含 Chromium 运行依赖和项目中文字体：

```bash
cd ResumeMaker-backend
mvn clean package -DskipTests
docker build -t resumemaker-backend .
docker run -d --name resumemaker-backend -p 8102:8102 resumemaker-backend
```

更完整的 Redis、Qdrant 和运维说明见 [部署文档](ResumeMaker-backend/DEPLOY.md)。

## 主要接口

所有路径均以 `/api` 开头。

| 模块 | 示例接口 | 说明 |
| --- | --- | --- |
| 认证 | `POST /auth/login` | 登录并获取 JWT |
| 模板 | `GET /template/list` | 查询模板 |
| 简历 | `GET /resume/{id}` | 获取简历及模块数据 |
| 保存 | `PUT /resume/{id}/modules` | 批量保存模块 |
| 解析 | `POST /parse/upload` | 上传 PDF/DOCX 并解析 |
| PDF | `POST /export/pdf` | Chromium 原生 PDF 导出 |
| Word | `GET /export/docx/{resumeId}` | Word 导出 |

后端启用 Knife4j/OpenAPI 后，可通过 `/api/doc.html` 查看完整接口文档。

## 开源前安全检查

仓库公开前务必完成以下操作：

1. 轮换数据库、Redis、COS、JWT 和 AI 服务的全部现有凭据。
2. 从受版本控制的生产配置中移除真实地址、账号和密钥。
3. 检查 Git 历史；仅修改当前文件不能删除历史提交里的密钥。
4. 添加适合项目的 `LICENSE` 文件。
5. 在独立测试环境验证文件代理、上传和 PDF 渲染接口。

## 贡献

欢迎通过 Issue 和 Pull Request 改进模板、编辑体验、分页算法及导出稳定性。提交前请阅读 [AGENT.md](AGENT.md)，并至少完成受影响子项目的构建检查。
