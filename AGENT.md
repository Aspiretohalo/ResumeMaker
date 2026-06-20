# AGENT.md

本文件为在 ResumeMaker 仓库中工作的开发者和自动化编码代理提供约定。

## 仓库边界

- `ResumeMaker-frontend/`：Vue 3 + Vite 前端。
- `ResumeMaker-backend/`：Java 21 + Spring Boot 后端。
- 保留用户已有修改；不要重置、覆盖或格式化无关文件。
- 不要提交密钥、令牌、密码、生产地址或个人数据。

## 常用命令

前端：

```bash
cd ResumeMaker-frontend
pnpm install
pnpm dev
pnpm build
```

后端：

```bash
cd ResumeMaker-backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
mvn test
```

除非用户明确允许，不要使用 Maven 作为自动验证手段。优先进行针对性的源码检查，并运行 `pnpm build` 验证前端修改。

## 实现约定

### 前端

- 使用 Vue 3 Composition API 和 `<script setup>`。
- API 请求集中放在 `src/api/`，统一经过 `src/utils/request.js`。
- 编辑器状态通过 `src/store/modules/editor.js` 管理；避免组件绕过 store 修改持久化数据。
- 简历视觉模块位于 `src/views/editor/modules/`，网页预览和 PDF 必须复用同一份 DOM 与 CSS。
- 修改分页、A4 尺寸或字号时，同时检查预览、图片导出和 PDF 导出。
- 保持移动端断点可用，不要只验证桌面布局。

### 后端

- 通用基础设施放在 `core`，简历领域代码放在 `resume`。
- Controller 只处理参数、鉴权上下文和响应；业务逻辑放入 Service。
- 继续使用统一异常、错误码和响应结构。
- 新增数据访问逻辑时同步维护 Mapper 接口与 XML。
- 配置项优先使用环境变量，不得把真实凭据写入 `application-*.yml`。

### PDF 导出

- PDF 必须保留原生文字和超链接，禁止以整页截图替代。
- 前端通过 `buildPdfDocument()` 提交编辑器实际 DOM、CSS 和内嵌图片。
- 后端 `BrowserPdfService` 必须保持单线程调用 Playwright；Playwright 对象不可跨线程使用。
- 不要移除队列容量、网络阻断、JavaScript 禁用和渲染超时保护。
- Docker 中 Playwright 版本必须与 `pom.xml` 中的 Playwright Java 版本一致。
- 调整导出链路后检查日志中的预热、排队、DOM 加载和 PDF 生成耗时。

## 验证清单

根据改动范围选择最小但充分的验证：

- 前端：`pnpm build`。
- API：核对前后端路径、方法、请求体和 Blob 响应是否一致。
- PDF：确认页数、A4 尺寸、中文字体、可复制文字、可点击链接和下载文件名。
- 样式：确认姓名与章节标题字号不同，网页预览和 PDF 一致。
- 安全：确认渲染器不访问用户提供的任意外部地址。
- 数据库：涉及表结构时提供迁移脚本，不直接改写已有生产数据。

## 提交建议

采用清晰的 Conventional Commits，例如：

```text
feat(pdf): add bounded Chromium PDF rendering
fix(editor): keep preview and export typography aligned
docs: add repository documentation
```

