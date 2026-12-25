# 星火招新（SparkLink）需求与实现规格说明书

> 版本：v1.0（2026-12-26）  
> 方向：校园服务 · 社团招新  
> 一句话定位：**为高校学生社团打造的招新报名与智能问答 Web 平台，让学生一站找到心仪社团，让社团负责人高效发布岗位、筛选报名。**

---

## 1. 背景与问题

每年开学季，社团招新信息散落在公众号推文、微信群接龙、线下摆摊和纸质报名表中：

- **对学生**：不知道有哪些社团在招新、自己是否满足要求、什么时候截止，报名后也查不到进度。
- **对社团负责人**：收集 Excel 报名表后人工汇总，重复沟通“零基础能不能来”“什么时候面试”，面试安排与录取状态难以同步。
- **对校园组织者**：缺少统一的招新数据视图，社团之间信息不对称。

星火招新把「发现社团 → 查看岗位 → 提交报名 → 审核流转 → 进度反馈 → 智能答疑」做成一个完整闭环。

## 2. 目标用户与核心痛点

| 角色 | 典型场景 | 核心痛点 | 平台提供的能力 |
| --- | --- | --- | --- |
| 在校学生（`STUDENT`） | 开学想加入 1–2 个社团，但不了解社团特色与时间冲突 | 信息分散、要求不透明、报名后无反馈 | 社团/岗位检索、一键报名、我的报名进度、撤回与重新报名 |
| 社团负责人（`CLUB_ADMIN`） | 负责本社团招新，需要发布岗位、筛选简历、安排面试 | 手工收集表格、无法隔离其他社团数据 | 本社团岗位增删改查、报名审核状态机、名额控制、统计概览 |
| 访客 / 新生 | 想先了解“零基础能不能报”“哪个社团快截止” | 招新季咨询重复回答 | 公开浏览 + 招新小助手 7×24 问答（大模型 + 本地知识库兜底） |

## 3. 范围

### 3.1 本期范围（In Scope）

- 学生注册、登录、退出；角色分为学生与社团管理员。
- 社团广场：社团列表、关键词搜索、分类筛选、社团详情。
- 招新岗位：公开列表/详情、分类与关键词筛选、报名截止判断。
- 报名闭环：学生提交报名、查看我的报名、撤回、撤回后重新提交。
- 审核闭环：社团管理员查看本社团报名、流转状态（待审核 → 面试 / 录取 / 未通过）、填写审核备注、名额校验。
- 岗位管理：社团管理员对本社团岗位进行新增、编辑、开放/关闭、删除（无报名时）。
- 招新小助手：基于数据库检索的问答 Agent；支持 OpenAI 兼容大模型，未配置密钥、超时、异常时自动降级为本地知识库回答，并给出引用来源。
- 工程能力：统一错误响应、404/500 页面、输入校验、CSRF、权限隔离、请求日志与 TraceId、`/health` 健康检查、Docker Compose 部署、GitHub Actions CI/CD、自动化测试。

### 3.2 非目标（Out of Scope）

- 在线支付、社团会费、复杂面试排期系统。
- 第三方统一身份认证（学校 CAS）、短信验证码。
- 富文本编辑器、图片上传、对象存储。
- 多租户 SaaS、国际化。

## 4. 角色与权限矩阵

| 能力 | 访客 | 学生 `STUDENT` | 社团管理员 `CLUB_ADMIN` |
| --- | --- | --- | --- |
| 浏览社团 / 岗位 / 使用小助手 | ✅ | ✅ | ✅ |
| 注册 / 登录 | ✅ | — | — |
| 提交报名 / 查看我的报名 / 撤回 | ❌ | ✅ 仅本人 | ❌ |
| 管理岗位（增删改、开关） | ❌ | ❌ | ✅ 仅本社团 |
| 查看与审核报名 | ❌ | ❌ | ✅ 仅本社团岗位 |
| 健康检查 `/health` | ✅ | ✅ | ✅ |

**数据隔离规则**

1. 学生只能读取、撤回自己的报名；访问他人报名返回 403。
2. 社团管理员账号绑定唯一 `club_id`，所有 `/api/admin/**` 查询与写入都会再次以 `club_id` 为条件校验，不能通过修改请求参数越权操作其他社团的数据。
3. 前端不包含任何数据库口令或大模型密钥；所有敏感配置仅来自服务端环境变量。

## 5. 核心业务流程

### 5.1 学生报名主流程

1. 访客进入首页 / 社团广场，浏览开放中的招新岗位（已关闭或已过截止日的岗位不显示“报名”入口）。
2. 点击“立即报名”：未登录则弹出登录框；登录成功后继续报名。
3. 填写手机号、报名动机（10–500 字）、相关经历（选填）。
4. 后端校验：学生角色、岗位开放且在截止日内、未重复报名、字段合法；成功后生成 `PENDING` 报名记录。
5. 学生在「我的报名」查看进度、审核备注；在 `PENDING` / `INTERVIEW` 阶段可撤回；已撤回且岗位仍开放时可重新提交。

### 5.2 社团管理员审核主流程

1. 管理员登录后进入「社团工作台」，只能看到自己社团的岗位与报名。
2. 在报名列表中按状态 / 岗位筛选，打开报名材料，选择流转结果并填写备注。
3. 状态机：
   - `PENDING` → `INTERVIEW` / `ACCEPTED` / `REJECTED`
   - `INTERVIEW` → `ACCEPTED` / `REJECTED`
   - `PENDING` / `INTERVIEW` →（学生操作）`WITHDRAWN`
   - `ACCEPTED` / `REJECTED` / `WITHDRAWN` 为终态，管理员不可再变更。
4. 流转为 `ACCEPTED` 前检查名额：若已录取人数 ≥ 岗位名额，返回 `409 QUOTA_FULL`，阻止超额录取。
5. 审核结果与备注立即对学生可见。

### 5.3 招新小助手问答流程

1. 用户输入问题（2–300 字）。
2. 服务端按会话限流（默认 15 次/分钟，超出返回 429）。
3. **检索**：从数据库读取社团与岗位，按关键词/标签/分类/问题意图打分，选出相关条目并拼装为受控知识上下文（RAG）。
4. **生成**：
   - 若配置了 `LLM_API_KEY` 且熔断器为关闭状态：调用 OpenAI 兼容的 `/chat/completions` 接口，要求模型只依据上下文回答。
   - 未配置密钥、调用超时、HTTP 非 2xx、响应格式异常、熔断开启：自动切换到**本地知识库兜底生成器**，按“问候 / 报名流程 / 截止时间 / 要求与零基础 / 社团推荐 / 未命中”等意图生成基于真实数据的回答。
5. 返回 `answer`、`mode`（`LLM` / `FALLBACK`）、`sources`（引用社团/岗位）、`suggestions`（追问建议）、`latencyMs`。
6. 连续失败达到阈值（默认 3 次）后熔断 60 秒，避免每次请求都等待超时；成功调用后计数清零。

## 6. 数据模型

数据库：MySQL 8.0（生产/Docker）；H2（MySQL 兼容模式，用于本地快速启动与自动化测试）。ORM：Spring Data JPA。

### 6.1 表结构

**users 用户表**

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | PK, AUTO_INCREMENT | 用户 ID |
| username | VARCHAR(40) | UNIQUE, NOT NULL | 登录名（4–20 位字母/数字/下划线/点，统一小写） |
| password_hash | VARCHAR(100) | NOT NULL | BCrypt 哈希，永不返回前端 |
| display_name | VARCHAR(60) | NOT NULL | 显示名 |
| email | VARCHAR(120) | NOT NULL | 邮箱 |
| role | VARCHAR(20) | NOT NULL | `STUDENT` / `CLUB_ADMIN` |
| club_id | BIGINT | FK → clubs.id, NULL | 社团管理员所属社团；学生为 NULL |
| created_at | TIMESTAMP | NOT NULL | 创建时间 |

**clubs 社团表**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | 社团 ID |
| name | VARCHAR(80) UNIQUE | 社团名称 |
| category | VARCHAR(30) | 枚举：`TECH` / `ART` / `SPORTS` / `PUBLIC_WELFARE` / `ACADEMIC` / `LIFESTYLE` |
| badge | VARCHAR(8) | 社团单字徽章（如“吉”“码”） |
| accent | VARCHAR(16) | 主题色 HEX（如 `#FF6B3D`） |
| tagline | VARCHAR(160) | 一句话口号 |
| description | TEXT | 社团介绍 |
| meeting_time | VARCHAR(120) | 常规活动时间 |
| location | VARCHAR(120) | 活动地点 |
| contact | VARCHAR(120) | 招新咨询方式 |
| tags | VARCHAR(255) | 英文逗号分隔的标签 |
| founded_year | INT | 成立年份 |
| created_at | TIMESTAMP | 创建时间 |

**recruitments 招新岗位表**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | 岗位 ID |
| club_id | BIGINT FK → clubs.id | 所属社团 |
| title | VARCHAR(80) | 岗位名称 |
| description | TEXT | 岗位介绍 |
| requirements | TEXT | 要求与加分项 |
| quota | INT | 计划名额（1–200） |
| deadline | DATE | 报名截止日（含当日） |
| status | VARCHAR(20) | `OPEN` / `CLOSED` |
| created_at / updated_at | TIMESTAMP | 时间戳 |

> `accepting = status == OPEN && deadline >= 今天`。`OPEN` 但已过截止日的岗位视为不再接受报名，前端展示为“已截止”。

**applications 报名表**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | 报名 ID |
| recruitment_id | BIGINT FK → recruitments.id | 报名岗位 |
| applicant_id | BIGINT FK → users.id | 报名学生 |
| phone | VARCHAR(20) | 联系电话（`^1[3-9]\d{9}$`） |
| motivation | VARCHAR(500) | 报名动机（10–500 字） |
| experience | VARCHAR(300) | 相关经历（选填，≤300 字） |
| status | VARCHAR(20) | `PENDING` / `INTERVIEW` / `ACCEPTED` / `REJECTED` / `WITHDRAWN` |
| review_note | VARCHAR(300) | 社团审核备注 |
| created_at / updated_at | TIMESTAMP | 时间戳 |

**约束**：`UNIQUE(recruitment_id, applicant_id)`，同一学生对同一岗位仅保留一条报名记录；撤回后重新报名会复用该记录并重置为 `PENDING`。

### 6.2 关系

```
clubs 1 ──< recruitments 1 ──< applications >── 1 users
  │ 1                                                      
  └──< users (club_id, 仅 CLUB_ADMIN)
```

## 7. 接口契约

- 基础路径：`/api`；请求/响应均为 `application/json; charset=utf-8`（登录接口为 `application/x-www-form-urlencoded`）。
- 鉴权：Session Cookie（`JSESSIONID`）+ CSRF 双提交 Cookie；写请求须带请求头 `X-XSRF-TOKEN`（令牌从 `GET /api/auth/csrf` 或 Cookie `XSRF-TOKEN` 获取）。
- 统一错误响应：

```json
{
  "timestamp": "2026-12-26T02:00:00Z",
  "status": 409,
  "code": "QUOTA_FULL",
  "message": "该岗位名额已满，无法继续录取",
  "path": "/api/admin/applications/3/status",
  "traceId": "8f2c1d9a",
  "fieldErrors": { "phone": "手机号格式不正确" }
}
```

### 7.1 认证与元数据

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/auth/csrf` | 公开 | 返回 `{token, headerName}` 并写入 `XSRF-TOKEN` Cookie |
| POST | `/api/auth/register` | 公开 | 注册学生：`{username, password, displayName, email}` → `201 UserView` |
| POST | `/api/auth/login` | 公开 | 表单字段 `username`、`password`；成功 `200 UserView`，失败 `401` |
| POST | `/api/auth/logout` | 登录 | 使会话失效，返回 `{message}` |
| GET | `/api/auth/session` | 公开 | 登录态探测：`{authenticated, user}`，未登录返回 `authenticated=false`（前端初始化使用，避免 401 噪音） |
| GET | `/api/auth/me` | 登录 | 当前用户信息；未登录返回 `401` |
| GET | `/api/meta` | 公开 | 分类、状态字典、平台统计、AI 运行模式 |
| GET | `/health` | 公开 | 应用与数据库健康状态；DB 异常返回 503 |

### 7.2 社团与岗位

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/clubs?category=&q=` | 公开 | 社团列表；`q` 匹配名称、口号、描述、标签；返回 `openRecruitmentCount` |
| GET | `/api/clubs/{id}` | 公开 | 社团详情 + 当前可展示岗位（OPEN） |
| GET | `/api/recruitments?category=&q=&status=` | 公开 | 默认返回全部 OPEN 岗位（含已截止，`accepting=false`），按截止日升序；`q` 匹配岗位/社团/要求/标签 |
| GET | `/api/recruitments/{id}` | 公开 | 岗位详情 |

### 7.3 学生报名

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/applications` | `STUDENT` | `{recruitmentId, phone, motivation, experience}` → `201 ApplicationView` |
| GET | `/api/applications/mine` | `STUDENT` | 仅本人报名，按更新时间倒序 |
| POST | `/api/applications/{id}/withdraw` | `STUDENT` | 仅本人且状态为 `PENDING` / `INTERVIEW`；成功返回更新后的报名 |

### 7.4 社团管理员

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/recruitments` | `CLUB_ADMIN` | 本社团全部岗位，含各状态报名计数 |
| POST | `/api/admin/recruitments` | `CLUB_ADMIN` | `{title, description, requirements, quota, deadline}`，创建后为 `OPEN` |
| PUT | `/api/admin/recruitments/{id}` | `CLUB_ADMIN` | 更新本社团岗位；名额不得低于已录取人数 |
| PATCH | `/api/admin/recruitments/{id}/status` | `CLUB_ADMIN` | `{status: "OPEN"|"CLOSED"}` |
| DELETE | `/api/admin/recruitments/{id}` | `CLUB_ADMIN` | 仅允许删除无报名记录的岗位，否则 `409 RECRUITMENT_HAS_APPLICATIONS` |
| GET | `/api/admin/applications?recruitmentId=&status=` | `CLUB_ADMIN` | 本社团报名列表（含学生材料与联系方式），可按岗位/状态过滤 |
| PATCH | `/api/admin/applications/{id}/status` | `CLUB_ADMIN` | `{status: "INTERVIEW"|"ACCEPTED"|"REJECTED", note}`；校验状态机与名额 |

### 7.5 招新小助手

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/ai/ask` | 公开（会话限流） | `{message}`（2–300 字）→ `{answer, mode, sources[], suggestions[], latencyMs, fallbackReason?}` |

`mode`：`LLM` 表示由大模型生成；`FALLBACK` 表示使用本地知识库兜底。`sources` 元素：`{type: "CLUB"|"RECRUITMENT", clubId, recruitmentId?, label}`。

### 7.6 状态码约定

| HTTP | code 示例 | 触发场景 |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` / `BAD_REQUEST` | 字段校验失败、JSON 无法解析、参数类型错误 |
| 401 | `UNAUTHORIZED` / `BAD_CREDENTIALS` | 未登录、登录失败 |
| 403 | `FORBIDDEN` / `CSRF_INVALID` | 角色越权、跨社团访问、CSRF 校验失败 |
| 404 | `NOT_FOUND` | 资源不存在或未知 API |
| 405 | `METHOD_NOT_ALLOWED` | 请求方法不支持 |
| 409 | `DUPLICATE_USERNAME` / `ALREADY_APPLIED` / `RECRUITMENT_CLOSED` / `INVALID_STATUS_TRANSITION` / `QUOTA_FULL` | 业务冲突 |
| 429 | `RATE_LIMITED` | 小助手提问过于频繁 |
| 500 | `INTERNAL_ERROR` | 未预期异常（不泄露堆栈与敏感信息） |

## 8. 页面与交互

单页应用（原生 JavaScript + History 无关的 Hash 路由），由 Spring Boot 静态资源托管，无 Node 构建依赖。

| 视图 | 路由 | 关键内容 |
| --- | --- | --- |
| 首页 | `#/` | 主视觉、实时统计、热门岗位、流程说明、AI 入口、社团预览 |
| 社团广场 | `#/clubs` | 搜索、分类筛选、社团卡片 |
| 社团详情 | `#/clubs/{id}` | 社团信息、标签、在招岗位、报名 |
| 招新岗位 | `#/recruitments` | 搜索、分类、截止状态、报名 |
| 招新小助手 | `#/assistant` | 对话区、引用来源、模式标识、建议问题 |
| 我的报名 | `#/me` | 学生报名列表、进度、审核备注、撤回、重新报名 |
| 社团工作台 | `#/admin` | 统计、报名审核（筛选/详情/流转）、岗位管理（增改删/开关） |
| 未知路由 | 任意非法 hash | 站内 404 视图 |

服务端对非 API 的未知路径返回统一 404 HTML 页面；`/api/**` 返回 JSON 错误；未捕获异常返回统一 500 页面或 JSON。所有用户输入在输出到页面前进行 HTML 转义。

## 9. 非功能需求

- **安全**：BCrypt 密码；会话固定攻击防护由 Spring Security 默认处理；CSRF 双提交；CSP `default-src 'self'`、`frame-ancestors 'none'`；输入长度/格式校验；错误响应不泄露堆栈；日志不记录密码、密钥与完整报名隐私内容。
- **可观测性**：每个请求带 `X-Trace-Id` 并写入日志 MDC；记录方法、路径、状态码、耗时；`/health` 检查数据库连通性，供 Docker healthcheck 与外部可用性监控使用。
- **持久化**：MySQL 使用命名卷 `mysql_data`；应用容器重启、重新构建镜像后数据仍在。
- **性能**：首页首屏接口合并为少量请求；小助手超时默认 3s 连接 + 12s 读取，失败快速降级；连接池上限 10。
- **可移植**：Docker Compose 一键启动；GitHub Actions 使用 Maven 缓存；镜像使用可覆盖的 `MAVEN_IMAGE` / `JRE_IMAGE` 构建参数。

## 10. 验收标准（Given / When / Then）

1. **注册登录**：Given 访客提供合法注册信息，When 提交注册并登录，Then 返回学生身份且可访问 `/api/applications/mine`；未登录访问受保护接口返回 401。
2. **浏览筛选**：Given 已加载种子数据，When 按分类“艺术文化”或关键词“吉他”筛选，Then 只返回匹配社团/岗位，且已关闭岗位不出现在公开岗位列表。
3. **报名闭环**：Given 学生已登录且岗位开放，When 提交合法报名，Then 返回 201 与 `PENDING`；重复报名返回 409；学生可在“我的报名”看到记录并撤回；撤回后重新提交恢复为 `PENDING`。
4. **截止校验**：Given 岗位已过截止日或状态为 `CLOSED`，When 学生报名，Then 返回 409 `RECRUITMENT_CLOSED`。
5. **审核流转**：Given 管理员查看本社团 `PENDING` 报名，When 依次流转为 `INTERVIEW`、`ACCEPTED` 并填写备注，Then 学生端可见最新状态与备注；非法流转（如 `REJECTED → ACCEPTED`）返回 409。
6. **名额控制**：Given 岗位名额为 1 且已有 1 人录取，When 管理员再录取另一人，Then 返回 409 `QUOTA_FULL`，数据不变。
7. **权限与隔离**：Given 音乐社管理员已登录，When 请求修改代码社岗位或查看代码社报名，Then 返回 403 或数据不包含代码社记录；学生调用管理接口返回 403；学生撤回他人报名返回 403。
8. **岗位管理**：Given 管理员已登录，When 新建、编辑、关闭、删除（无报名）本社团岗位，Then 数据即时生效；删除有报名的岗位返回 409。
9. **AI 兜底**：Given 未配置 `LLM_API_KEY`，When 提问“零基础可以加入吉他社吗？”，Then 返回 `mode=FALLBACK`，答案包含种子数据中吉他社真实要求且 `sources` 含吉他社；Given 大模型返回 500 或超时，Then 仍返回 200 的兜底答案并标记 `FALLBACK`。
10. **AI 熔断与限流**：Given 连续失败达到阈值，When 再次提问，Then 不再调用大模型而直接兜底；Given 同一会话一分钟内超过限额，Then 返回 429。
11. **健康检查**：Given 应用与数据库正常，When `GET /health`，Then 返回 200 且 `status=UP`、`checks.database=UP`。
12. **错误页面**：When 访问未知页面或未知 API，Then 分别返回 404 HTML 页面或 404 JSON；When 发生未捕获异常，Then 返回 500 页面/JSON 且包含 `traceId`。

## 11. 可验证小任务清单

| 序号 | 任务 | 验收标准 | 对应模块 |
| --- | --- | --- | --- |
| T1 | 搭建 Spring Boot 脚手架、配置 H2/MySQL 双环境、Checkstyle、`.env.example` | `mvn -q compile` 通过；`.env` 被忽略 | 工程基础 |
| T2 | 数据模型与种子数据：用户、社团、岗位、报名；BCrypt 演示账号 | 启动后 `/api/clubs` 返回 8 个社团、公开岗位 ≥ 10，演示账号可登录 | domain / config |
| T3 | 注册、登录、退出、`/api/auth/me`、CSRF 流程 | 自动化测试覆盖注册 → 登录 → 访问受保护接口 → 退出 | security / web |
| T4 | 社团与岗位公开查询、搜索、分类筛选、详情 | 按分类/关键词筛选结果正确；关闭岗位不公开 | service / web |
| T5 | 学生报名闭环：提交、重复校验、截止校验、我的报名、撤回、重新报名 | 接口测试覆盖完整状态变更 | service / web |
| T6 | 社团管理端：岗位 CRUD、开放/关闭、报名筛选、审核状态机、名额校验 | 越权与非法流转均被拒绝；名额满返回 409 | service / web |
| T7 | 招新小助手：检索增强、OpenAI 兼容调用、超时/失败兜底、熔断、限流 | 无密钥、500、超时三种场景均返回可用兜底答案；熔断与 429 被测 | service |
| T8 | 单页前端：8 个视图、响应式布局、登录弹窗、报名/审核弹窗、AI 对话、加载与空状态 | 真实浏览器完成主流程，无控制台错误、无横向溢出 | static |
| T9 | 错误处理与可观测性：统一 JSON 错误、404/500 页面、TraceId 日志、`/health` | 测试覆盖 404 HTML/JSON、校验错误、500 与健康检查 | web |
| T10 | 容器化与 CI/CD：Dockerfile、Compose、GitHub Actions（lint/test/build/deploy）、自动化部署、失败阻断与修复记录 | 主分支推送后自动部署，线上 `/health` 200；失败流水线不触发部署 | ops |
| T11 | 文档与交付：README、spec、AI_LOG、CI/CD 说明、手工验收清单、实训报告、源码 zip | 文档与实际地址、截图、运行记录一致 | docs |

## 12. 演示账号（种子数据）

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 学生 | `student` | `Student@123` | 林小满，已有 3 条示例报名 |
| 学生 | `student2` | `Student@123` | 陈屿，用于演示多申请人 |
| 拾光吉他社管理员 | `admin.music` | `Admin@123` | 管理吉他社岗位与报名 |
| 代码星图工作室管理员 | `admin.tech` | `Admin@123` | 用于验证社团间数据隔离 |

> 演示账号仅用于课程验收，生产环境请通过 `SEED_DATA=false` 关闭种子数据并修改口令。
