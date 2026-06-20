# ResumeMaker 后端

基于 SpringBoot3 + Java21 的简历制作器后端服务，采用 `core`（通用基础设施）+ `resume`（简历业务）的分包架构。

## 技术栈

| 类别 | 技术 | 版本 |
|------|------|------|
| 框架 | Spring Boot | 3.2.5 |
| 语言 | Java | 21（虚拟线程） |
| ORM | MyBatis-Plus | 3.5.5 |
| 数据库 | MySQL | 8 |
| 缓存 | Redis | - |
| 认证 | JWT（Hutool） | - |
| API文档 | Knife4j | 4.5.0 |
| AI | LangChain4j | 1.0.0-alpha1 |
| 对象存储 | 腾讯云 COS | - |
| PDF解析 | Apache PDFBox | 3.0.1 |
| Word解析/导出 | Apache POI | 5.2.5 |
| PDF导出 | Flying Saucer | 9.3.1 |
| 工具库 | Hutool | 5.8.40 |

## 项目结构

```
src/main/java/com/busymango/resumemaker/
├── ResumeMakerApplication.java              # 启动类
│
├── core/                                     # ========== 通用基础设施 ==========
│   ├── annotation/
│   │   ├── AuthCheck.java                   # 角色权限校验注解
│   │   ├── PublicApi.java                   # 标记公开接口（免登录）
│   │   └── RateLimit.java                   # 限流注解
│   ├── aop/
│   │   ├── UserAspect.java                  # 【核心】AOP 认证切面，JWT校验 + UserContext写入
│   │   ├── LogInterceptor.java              # 请求日志切面
│   │   └── RateLimitAspect.java             # 限流切面
│   ├── common/
│   │   ├── BaseResponse.java                # 统一响应体 {code, data, message}
│   │   ├── ErrorCode.java                   # 错误码枚举 (0=成功, 40100=未登录, 40300=禁止...)
│   │   ├── ResultUtils.java                 # 响应工具类 success()/error()
│   │   ├── UserContext.java                 # 【核心】ThreadLocal 用户上下文
│   │   ├── PageRequest.java                 # 通用分页请求
│   │   └── DeleteRequest.java               # 通用删除请求
│   ├── config/
│   │   ├── CorsConfig.java                  # 跨域配置
│   │   ├── CosClientConfig.java             # 腾讯云COS配置（条件装配）
│   │   ├── JwtProperties.java               # JWT密钥配置
│   │   ├── WebMvcConfig.java                # MVC配置（资源映射、SSE超时）
│   │   ├── MyBatisPlusMetaObjectHandler.java # 自动填充
│   │   ├── PasswordEncoderConfig.java       # BCrypt密码编码器
│   │   ├── RedisConfig.java                 # Redis配置
│   │   ├── JsonConfig.java                  # Jackson配置
│   │   └── SmsProperties.java               # 短信配置
│   ├── constant/
│   │   ├── CommonConstant.java              # 通用常量
│   │   └── FileConstant.java                # 文件常量
│   ├── controller/
│   │   └── FileController.java              # 文件上传接口（COS）
│   ├── exception/
│   │   ├── BusinessException.java           # 业务异常
│   │   ├── GlobalExceptionHandler.java      # 全局异常处理器
│   │   └── ThrowUtils.java                  # 断言工具
│   ├── manager/
│   │   └── CosManager.java                  # COS对象存储操作（上传/下载）
│   ├── mapper/
│   │   └── FileInfoMapper.java              # 文件信息Mapper
│   ├── model/
│   │   ├── dto/
│   │   │   ├── PageVO.java                  # 分页VO
│   │   │   └── file/
│   │   │       └── UploadFileRequest.java   # 上传请求
│   │   └── enums/
│   │       └── FileUploadBizEnum.java       # 文件业务类型枚举
│   └── utils/
│       ├── JwtUtils.java                    # JWT工具（Hutool实现）
│       ├── DateUtil.java                    # 日期工具
│       ├── ImageUtil.java                   # 图片工具
│       ├── NetUtils.java                    # 网络工具
│       ├── SqlUtils.java                    # SQL工具
│       ├── StringUtil.java                  # 字符串工具
│       ├── SpringContextUtils.java          # Spring上下文工具
│       └── DynamicEntityToVOConverter.java  # 实体转VO工具
│
├── resume/                                   # ========== 简历业务模块 ==========
│   ├── common/dto/
│   │   ├── LoginDTO.java                    # 登录请求
│   │   ├── RegisterDTO.java                 # 注册请求
│   │   ├── UserInfoVO.java                  # 用户信息响应
│   │   ├── TemplateDTO.java                 # 模板创建/更新请求
│   │   ├── TemplateVO.java                  # 模板详情响应（含模块）
│   │   ├── TemplateModuleDTO.java           # 模板模块请求
│   │   ├── TemplateModuleVO.java            # 模板模块响应
│   │   ├── ResumeCreateDTO.java             # 创建简历请求
│   │   ├── ResumeUpdateDTO.java             # 更新简历请求
│   │   ├── ResumeVO.java                    # 简历详情响应（含模块数据）
│   │   ├── ResumeModuleDataDTO.java         # 模块数据请求
│   │   └── ResumeModuleDataVO.java          # 模块数据响应
│   ├── controller/
│   │   ├── AuthController.java              # 认证：登录、注册、用户信息
│   │   ├── TemplateController.java          # 模板 CRUD + 模块管理
│   │   ├── ResumeController.java            # 简历 CRUD + 复制 + 设为模板
│   │   ├── ParseController.java             # 简历上传解析
│   │   ├── ExportController.java            # 导出 PDF / Word
│   │   └── AdminController.java             # 管理端（模板发布、用户管理）
│   ├── entity/
│   │   ├── User.java                        # 用户
│   │   ├── ResumeTemplate.java              # 简历模板
│   │   ├── TemplateModule.java              # 模板模块配置
│   │   ├── Resume.java                      # 用户简历
│   │   ├── ResumeModuleData.java            # 简历模块数据
│   │   └── ResumeParseTask.java             # 解析任务
│   ├── mapper/
│   │   ├── UserMapper.java
│   │   ├── ResumeTemplateMapper.java
│   │   ├── TemplateModuleMapper.java
│   │   ├── ResumeMapper.java
│   │   ├── ResumeModuleDataMapper.java
│   │   └── ResumeParseTaskMapper.java
│   ├── service/
│   │   ├── UserService.java
│   │   ├── TemplateService.java
│   │   ├── TemplateModuleService.java
│   │   ├── ResumeService.java
│   │   ├── ResumeModuleDataService.java
│   │   ├── ResumeParseService.java
│   │   ├── ExportService.java
│   │   ├── AdminService.java
│   │   └── impl/                            # 所有服务实现
│   │       ├── UserServiceImpl.java
│   │       ├── TemplateServiceImpl.java
│   │       ├── TemplateModuleServiceImpl.java
│   │       ├── ResumeServiceImpl.java
│   │       ├── ResumeModuleDataServiceImpl.java
│   │       ├── ResumeParseServiceImpl.java
│   │       ├── ExportServiceImpl.java
│   │       └── AdminServiceImpl.java
│   └── util/
│       ├── FileUtil.java                    # PDF/Word 文本提取
│       └── ResumeParserUtil.java            # 规则解析引擎（文本→结构化JSON）

src/main/resources/
├── application.yml                           # 主配置（profile切换）
├── application-dev.yml                       # 开发环境配置
├── application-prod.yml                      # 生产环境配置
└── mapper/                                   # MyBatis XML 映射
    ├── UserMapper.xml
    ├── ResumeTemplateMapper.xml
    ├── TemplateModuleMapper.xml
    ├── ResumeMapper.xml
    ├── ResumeModuleDataMapper.xml
    └── ResumeParseTaskMapper.xml

sql/
└── init.sql                                  # 建库建表脚本
```

## 数据库设计（6张表）

| 表名 | 说明 |
|------|------|
| `user` | 用户（username, password, nickname, avatar, role） |
| `resume_template` | 简历模板（name, layout_config, style_config, is_system） |
| `template_module` | 模板模块配置（module_type, config_json, order_index） |
| `resume` | 用户简历（user_id, template_id, name, status） |
| `resume_module_data` | 简历模块数据（module_type, data_json, order_index） |
| `resume_parse_task` | 解析任务（file_url, status, result_json） |

## 认证流程

```
请求 → UserAspect (AOP)
         ├── 有 @PublicApi → 直接放行
         ├── 无 @PublicApi → 解析 JWT → 查 User → UserContext.set(userId, username, role)
         └── finally → UserContext.clear()
     → Controller → UserContext.getUserId() 获取当前用户
```

## API 接口

### 认证 `/auth`
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | /register | 用户注册 | @PublicApi |
| POST | /login | 用户登录（返回JWT） | @PublicApi |
| GET | /userinfo | 获取当前用户信息 | 需登录 |

### 模板 `/template`
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| GET | /list | 模板列表（分页） | @PublicApi |
| GET | /{id} | 模板详情（含模块） | 需登录 |
| POST | / | 创建模板 | 需登录 |
| PUT | /{id} | 更新模板 | 需登录 |
| DELETE | /{id} | 删除模板 | 需登录 |
| POST | /{id}/module | 添加模块 | 需登录 |
| PUT | /module/{id} | 更新模块 | 需登录 |
| DELETE | /module/{id} | 删除模块 | 需登录 |
| PUT | /{id}/module/sort | 模块排序 | 需登录 |

### 简历 `/resume`
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | / | 基于模板创建简历 |
| GET | /list | 我的简历列表 |
| GET | /{id} | 简历详情（含模块数据） |
| PUT | /{id} | 更新简历 |
| DELETE | /{id} | 删除简历 |
| POST | /{id}/copy | 复制简历 |
| POST | /{id}/to-template | 设为个人模板 |
| PUT | /{id}/modules | 批量保存模块数据 |
| DELETE | /module/{id} | 删除模块 |

### 解析 `/parse`
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /upload | 上传文件解析（PDF/DOCX → COS + 规则解析） |
| GET | /{id} | 查询解析结果 |

### 导出 `/export`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /pdf/{resumeId} | 导出 PDF |
| GET | /docx/{resumeId} | 导出 Word |

### 文件 `/file`
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /upload | 通用文件上传（COS） |

### 管理 `/admin`（需 ADMIN 角色）
| 方法 | 路径 | 说明 |
|------|------|------|
| PUT | /template/{id}/publish | 发布系统模板 |
| PUT | /template/{id}/unpublish | 下架模板 |
| GET | /user/list | 用户列表 |
| PUT | /user/{id}/disable | 禁用用户 |
| GET | /parse-task/list | 解析任务列表 |

> 所有接口统一前缀 `/api`（通过 `server.servlet.context-path` 配置）

## 统一响应格式

```json
{
  "code": 0,          // 0=成功, 40000=参数错误, 40100=未登录, 40300=禁止, 50000=系统错误
  "data": {},         // 业务数据
  "message": "ok"     // 描述信息
}
```

## 启动

```bash
# 1. 执行 sql/init.sql 建库建表
# 2. 修改 application-dev.yml 中的数据库/Redis/COS 配置
# 3. 启动
mvn spring-boot:run

# 访问 API 文档
http://localhost:8080/api/doc.html
```

## 环境配置

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `spring.datasource.url` | MySQL 连接 | localhost:3306/resume_maker |
| `spring.data.redis.host` | Redis 地址 | localhost |
| `jwt.secret` | JWT 密钥 | 内置默认值 |
| `cos.client.accessKey` | COS AK | 需配置 |
| `cos.client.secretKey` | COS SK | 需配置 |
| `cos.client.bucket` | COS 桶名 | 需配置 |
| `langchain4j.open-ai.*` | LLM 配置 | DeepSeek |

## 本次修改记录

### 1. LangChain4j 大模型集成（简历智能解析）

- 接入 LangChain4j + DeepSeek 大模型，对上传的简历文本进行结构化整理
- 仅做内容归类（basicInfo / education / workExperience / projectExperience / skills），不修改原始表述
- AI 解析失败时自动降级为规则引擎 `ResumeParserUtil.parse()`
- 通过 `ai.parse.enabled` 配置项控制是否启用 AI 解析

**涉及文件：**
- `ResumeParseServiceImpl.java` — 核心解析逻辑，注入 `StreamingChatLanguageModel`
- `application-dev.yml` — LangChain4j OpenAI 兼容配置（base-url / api-key / model-name）

### 2. 流式输出避免超时

- 将大模型调用从阻塞式 `@AiService` 切换为 `StreamingChatLanguageModel` 流式输出
- 使用 `StreamingChatResponseHandler` + `CompletableFuture` 模式收集流式 token
- 最长等待 5 分钟，避免 HTTP 网关超时
- 删除了原有的 `ResumeAiService.java` 阻塞式接口
- 自动清理 AI 返回的 markdown 代码块包裹（` ```json ` / ` ``` `），并校验 JSON 合法性

**涉及文件：**
- `ResumeParseServiceImpl.java` — `parseWithAi()` 方法重写为流式
- yml 配置从 `chat-model` 改为 `streaming-chat-model`

### 3. 新增接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/parse/{id}/import` | 将解析结果导入为新简历 |
| POST | `/resume/{id}/module/add` | 为简历添加单个模块 |

**涉及文件：**
- `ParseController.java` — 新增 import 端点
- `ResumeController.java` — 新增 add module 端点
- `ResumeParseService.java` / `ResumeParseServiceImpl.java` — `importParseResult()` 实现
- `ResumeModuleDataService.java` / `ResumeModuleDataServiceImpl.java` — `addModuleData()` 实现

### 4. 预设系统模板

- 新增 `DataInitRunner.java`（`CommandLineRunner`），启动时自动检测并创建系统模板
- 预设模块：BASIC → EDUCATION → WORK → PROJECT → SKILL
- 同时提供 `sql/preset_template.sql` 手动插入脚本
