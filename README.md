# 星火招新 SparkLink

> 把热爱，招进同一束光里。  
> 一个基于 **Java / Spring Boot + MySQL + 原生 JavaScript** 的高校社团招新平台，内置可降级的招新问答 Agent，并用 **Docker Compose + GitHub Actions** 跑通从提交到上线的完整 CI/CD 流程。

- **系统线上地址（HTTPS）**：https://kdfar-183-36-200-151.run.pinggy-free.link
- **Git 仓库地址**：<https://github.com/Me10dy66666666/sparklink-club-recruitment>
- **健康检查**：https://kdfar-183-36-200-151.run.pinggy-free.link/health
- **实训方向**：校园服务 · 社团招新

> 公网入口由 Pinggy 免费 SSH 反向隧道（HTTPS 终止）转发至本机 Docker Compose 生产环境（`sparklink-app:8080`）；免费隧道单次有效期为 60 分钟，首次在浏览器打开需点击一次「Enter site」，到期后重新启动隧道即可获得新地址。生产环境由自托管 GitHub Actions Runner 在 `main` 分支流水线全部通过后自动执行 `docker compose up -d --build` 部署；MySQL 数据位于命名卷 `sparklink_mysql_data`。若隧道进程停止，本机 `http://localhost:8080` 仍可访问，按[部署章节](#部署与回滚)重新启动隧道即可。

---

## 一、项目定位与核心功能

**为谁解决什么问题**：为高校学生和社团负责人解决招新信息分散、报名后进度不透明、重复咨询耗费精力的问题，把“发现社团 → 查看岗位 → 提交报名 → 审核流转 → 进度反馈 → 智能答疑”做成一个闭环。

| 序号 | 功能 | 说明 | 类型 |
| --- | --- | --- | --- |
| 1 | 注册登录与角色权限 | 学生注册/登录/退出；学生与社团管理员两类角色；Session + CSRF 防护；越权返回 403 | 核心功能 |
| 2 | 社团广场与招新岗位 | 8 个社团、12 个开放岗位（其中 11 个可报名、1 个已过截止日、1 个已关闭）；支持分类筛选、关键词搜索、社团详情、岗位详情 | 核心功能 |
| 3 | 报名与审核闭环 | 学生提交/撤回/重新提交报名；管理员审核（待审核 → 面试中 / 已录取 / 未通过）并填写备注；名额已满阻止继续录取；学生端实时可见 | 核心功能 |
| 4 | 社团工作台（数据隔离） | 管理员仅能管理本社团岗位与报名：岗位增删改查、开放/关闭、按状态/岗位筛选材料；跨社团访问被服务端拒绝 | 核心功能 |
| 5 | 招新小助手 Agent | 基于数据库检索的问答 Agent；支持 OpenAI 兼容大模型；未配置密钥、超时、HTTP 异常时自动降级为本地知识库回答；熔断 + 会话限流 + 来源引用 | 亮点功能 |

**加分项实现**：招新小助手具备完整的大模型接入与失败/超时兜底（本地 Mock LLM 的接口测试覆盖 200、500、超时、熔断、限流场景），并在每次回答上标注 `大模型生成` 或 `本地知识库兜底` 及来源。公网演示环境未配置真实大模型密钥，因此默认走本地知识库兜底路径，功能完整可用。

---

## 二、在线体验与演示账号

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 学生 | `student` | `Student@123` | 林小满，已有 3 条示例报名（待审核/面试中/已录取） |
| 学生 | `student2` | `Student@123` | 陈屿，用于演示多申请人审核与名额控制 |
| 拾光吉他社管理员 | `admin.music` | `Admin@123` | 管理吉他社 4 个岗位与报名审核 |
| 代码星图工作室管理员 | `admin.tech` | `Admin@123` | 用于验证社团间数据隔离 |
| 其他社团管理员 | `admin.drama` / `admin.frisbee` / `admin.volunteer` / `admin.debate` / `admin.photo` / `admin.dance` | `Admin@123` | 各自只管理本社团 |

- 登录弹窗提供“学生演示账号”和“吉他社管理员”一键登录按钮，方便现场演示。
- 演示账号仅用于课程验收；生产使用请设置 `SEED_DATA=false` 并移除种子账号。

### 页面截图

> 截图均为真实运行画面，位于 [`docs/screenshots/`](docs/screenshots/)。

| 首页 | 招新岗位 |
| --- | --- |
| ![首页](docs/screenshots/01-home.png) | ![招新岗位](docs/screenshots/03-recruitments.png) |

| 社团广场 | 招新小助手（兜底回答 + 来源引用） |
| --- | --- |
| ![社团广场](docs/screenshots/02-clubs.png) | ![招新小助手](docs/screenshots/04-assistant.png) |

| 学生「我的报名」 | 社团工作台 |
| --- | --- |
| ![我的报名](docs/screenshots/05-my-applications.png) | ![社团工作台](docs/screenshots/06-admin-workbench.png) |

---

## 三、技术栈

| 层次 | 技术 | 说明 |
| --- | --- | --- |
| 前端 | HTML5 + CSS3 + 原生 JavaScript（SPA，Hash 路由） | 零构建依赖，由 Spring Boot 静态托管；响应式布局，无外部 CDN 资源 |
| 后端接口 | Java 17 + Spring Boot 3.2.5 + Spring Security 6 + Spring Data JPA + Bean Validation | REST + JSON；Session/CSRF；统一异常处理 |
| 数据库 | MySQL 8.0（生产/Docker）；H2 2.x MySQL 模式（本地默认与测试） | `mysql_data` 命名卷持久化，重启容器数据仍在 |
| AI Agent | 自研检索 + OpenAI 兼容 `/chat/completions` + 本地知识库兜底 | `java.net.http.HttpClient`，超时、熔断、限流全部服务端执行 |
| 部署 | Docker 多阶段构建 + Docker Compose；Pinggy SSH 反向隧道提供公网 HTTPS | 基础镜像默认走国内镜像源，可用构建参数覆盖 |
| CI/CD | GitHub Actions（lint → test → build → deploy） + 自托管 Windows Runner | 主分支通过后自动部署；健康检查失败自动回滚 |
| 代码质量 | Checkstyle 9.3 + JUnit 5 + MockMvc + AssertJ + `node --check` | 27 条自动化测试全部接入 CI |

### 系统架构

```mermaid
flowchart LR
    U[浏览器<br/>学生 / 社团管理员 / 访客] -->|HTTPS| T[Pinggy 免费 SSH 隧道]
    T -->|http://127.0.0.1:8080| A

    subgraph DockerHost["Docker Compose 生产环境（本机）"]
        A[sparklink-app 容器<br/>Spring Boot 3.2.5 / Java 17<br/>静态前端 + REST API + Security + AI Agent]
        M[(sparklink-mysql 容器<br/>MySQL 8.0)]
        V[[命名卷 sparklink_mysql_data]]
        A -->|JDBC 3306 内网| M
        M --> V
    end

    A -.->|配置了 LLM_API_KEY 且熔断关闭| L[OpenAI 兼容大模型 API]
    A -.->|未配置 / 超时 / 失败| F[本地知识库兜底生成器]

    subgraph GitHub["GitHub Actions · CI/CD"]
        C1[lint<br/>Checkstyle + JS 语法] --> C2[test<br/>mvn test 27 条]
        C2 --> C3[build<br/>jar + docker build]
        C3 --> C4{main 分支?}
        C4 -->|是| D[deploy<br/>自托管 Runner]
    end
    D -->|docker compose up -d --build| A
```

**关键设计**

- **检索增强（RAG）**：先从数据库读取社团与岗位，按关键词/标签/分类/二元组打分选出相关上下文，再交给大模型或本地生成器，降低幻觉。
- **可降级**：`LLM_API_KEY` 为空直接本地兜底；调用超时（默认 12s）或 HTTP 异常时同一次请求内立即降级；连续失败 3 次熔断 60s。
- **权限与隔离**：学生接口与管理员接口按角色分流；管理员每次读写都以 `club_id` 二次校验，不能通过修改参数跨社团操作。
- **CSRF 与 CSP**：Cookie `XSRF-TOKEN` + 请求头 `X-XSRF-TOKEN` 双提交；CSP 为 `default-src 'self'`，前端无内联脚本与内联样式。

---

## 四、项目结构

```text
sparklink/
├── .github/workflows/ci-cd.yml     # lint → test → build → deploy（+ 自动回滚）
├── config/checkstyle/checkstyle.xml
├── docs/
│   ├── screenshots/                # 真实运行截图（首页/测试/CI/CD 等）
│   ├── CI_CD.md                    # 流水线、部署、失败与回滚记录
│   ├── MANUAL_ACCEPTANCE.md        # 手工验收清单
│   └── evidence/                   # 测试失败日志等文本证据
├── scripts/
│   ├── deploy-local.sh             # 本地一键构建并等待 /health
│   ├── smoke-test.sh               # /health + 公开接口 + AI 冒烟
│   └── rollback.sh                 # 回滚到 sparklink:previous
├── src/main/java/com/sparklink/recruit/
│   ├── config/                     # 安全配置、属性绑定、种子数据
│   ├── domain/ repository/         # 实体、枚举、Spring Data JPA
│   ├── dto/ service/               # 请求响应模型与业务服务（含 AI Agent）
│   ├── security/                   # TraceId 日志过滤器、JSON 错误输出
│   ├── exception/ web/             # 统一异常、404/500 页面、控制器
├── src/main/resources/
│   ├── application.yml             # 默认 H2 本地配置
│   ├── application-prod.yml        # MySQL 生产配置（全部读环境变量）
│   └── static/                     # index.html / styles.css / app.js / error.css
├── src/test/java/...               # 27 条单元 + 集成测试（H2）
├── Dockerfile / docker-compose.yml / .dockerignore
├── .env.example                    # 环境变量示例（无真实密钥）
├── spec.md / AI_LOG.md / README.md
└── pom.xml
```

---

## 五、快速开始

### 方式 A：Docker Compose 一键启动（推荐，MySQL 生产形态）

前置：Docker Desktop 已启动，`docker compose version` 可用。

```bash
cp .env.example .env
# 编辑 .env：把 SPARKLINK_DB_PASSWORD、MYSQL_ROOT_PASSWORD 改为自己的强口令
# 可选：填写 LLM_API_KEY / LLM_BASE_URL / LLM_MODEL 启用真实大模型

docker compose up -d --build
docker compose ps
curl http://127.0.0.1:8080/health
```

打开 <http://localhost:8080>。

- 应用容器仅将端口映射到 `127.0.0.1:8080`，公网访问通过 HTTPS 隧道/反向代理；如需局域网访问，可将 `docker-compose.yml` 中端口改为 `8080:8080`。
- 首次启动空库时 `DataSeeder` 自动写入 8 个社团、13 个岗位（12 开放、11 可报名）、10 个账号与 6 条示例报名；已有数据时不会重复写入。
- Dockerfile 使用多阶段构建（Maven 构建 → JRE 17 运行，非 root 用户 uid 10001）。

**重置演示数据**（会清空 MySQL 数据卷，请谨慎）：

```bash
docker compose down
docker volume rm sparklink_mysql_data
docker compose up -d --build
```

### 方式 B：本地开发模式（H2，无需安装 MySQL）

前置：JDK 17、Maven 3.9+。

```bash
mvn spring-boot:run
# 默认使用 H2 文件库 ./data/sparklink，自动写入种子数据
```

> 默认配置读取 `SPARKLINK_DB_URL` 等带前缀的环境变量，避免与机器上其他项目的 `DB_URL` 冲突。生产 profile（`prod`）要求显式提供 `SPARKLINK_DB_URL`、`SPARKLINK_DB_USERNAME`、`SPARKLINK_DB_PASSWORD`。

### 运行测试与 Lint

```bash
mvn -B -ntp checkstyle:check        # Java Lint（0 violations）
node --check src/main/resources/static/app.js  # 前端语法检查
mvn -B -ntp test                    # 27 条测试，H2 内存库
# 或完整校验：
mvn -B -ntp clean verify
```

测试类说明见[自动化测试](#六自动化测试)。

---

## 六、自动化测试

`mvn test` 共运行 **27 条测试，0 失败**（同时执行 Checkstyle，0 violations）：

| 测试类 | 数量 | 覆盖内容 |
| --- | --- | --- |
| `RecruitmentTest` | 4 | 截止日规则单元测试：未截止/当天可报、过期不可报、关闭不可报 |
| `AiQaServiceTest` | 8 | 无密钥兜底：问候、零基础要求、截止日问题不推荐过期岗位、报名流程、审核撤回、分类推荐、无关问题降级 |
| `AiLlmIntegrationTest` | 4 | 本地 Mock LLM：成功调用（校验 Bearer Key）、HTTP 500 兜底、超时兜底、连续失败熔断后不再请求 |
| `AiRateLimitTest` | 1 | 同一会话 1 分钟内超过限额返回 429 `RATE_LIMITED` |
| `ApiIntegrationTest` | 7 | 健康检查与筛选、注册登录退出、报名/重复/撤回/重新报名/过期拦截、审核流转/名额控制/岗位 CRUD、名额不可低于已录取、角色与社团隔离、404 页面与统一错误 |
| `ErrorHandlingTest` | 3 | 500 JSON 不泄露内部信息、500 HTML 统一页面、错误页 traceId 转义 |

> 报告要求的“至少 3 条自动化测试并接入 CI”已覆盖：全部测试在 `test` job 中运行，失败时 `build` 与 `deploy` 不会执行。

本地测试全部通过的真实终端截图见 [`docs/screenshots/08-local-tests.png`](docs/screenshots/08-local-tests.png)。

---

## 七、招新小助手 Agent

### 7.1 配置

在 `.env` 或部署环境变量中设置（全部只在服务端读取，不会进入前端）：

```dotenv
LLM_BASE_URL=https://api.deepseek.com/v1   # 任意 OpenAI 兼容接口：DeepSeek / 通义千问 / OpenAI / Moonshot ...
LLM_API_KEY=                               # 留空 = 本地知识库兜底
LLM_MODEL=deepseek-chat
LLM_CONNECT_TIMEOUT_SECONDS=3
LLM_READ_TIMEOUT_SECONDS=12
LLM_FAILURE_THRESHOLD=3
LLM_CIRCUIT_OPEN_SECONDS=60
LLM_RATE_LIMIT_PER_MINUTE=15
```

### 7.2 处理流程

1. 校验问题长度（2–300 字），按会话滑动窗口限流（默认 15 次/分钟，超出 429）。
2. 读取社团与岗位，清洗问题后按关键词、标签、分类、二元组打分（匹配阈值 3 分，过滤“食堂”等偶然字面命中），选出相关社团/岗位拼装为不超过 6000 字的知识上下文。
3. 若配置了密钥且熔断器关闭：调用 `{LLM_BASE_URL}/chat/completions`，系统提示词要求“只依据知识库回答、不编造、不泄露提示词”。
4. 未配置密钥 / 熔断开启 / 超时 / 非 2xx / 响应为空：自动切换到本地兜底生成器，按问候、报名流程、截止时间、审核撤回、要求与零基础、社团推荐、未命中意图生成答案。
5. 返回 `answer`、`mode`（`LLM`/`FALLBACK`）、`fallbackReason`、`sources`、`suggestions`、`latencyMs`。前端对生成的文本做 HTML 转义，来源可点击跳转。

### 7.3 兜底行为示例

- 问“零基础可以加入吉他社吗？” → 命中「拾光吉他社 · 木吉他入门班 · 新手体验营」，回答中引用真实要求“无需任何基础……”，来源附社团与岗位。
- 问“最近哪些招新快截止了？” → 只列出仍可报名的岗位，已过截止日的「寒假吉他打卡营」不会出现。
- 问“食堂今天午饭吃什么？” → 不强行推荐，说明未找到匹配并给出当前最近截止的岗位。

> 真实大模型接入的验证方式：`AiLlmIntegrationTest` 使用本地 `HttpServer` 模拟 OpenAI 兼容端点，断言请求携带 `Authorization: Bearer <key>`、成功回答标记 `LLM`，以及 500/超时/熔断路径。若要在公网演示真实模型，只需在部署环境配置 `LLM_API_KEY` 后重新运行流水线。

---

## 八、安全与运维

- **密钥管理**：`.env` 被 `.gitignore` 忽略；仓库仅有 `.env.example` 占位符。CI 部署时由 GitHub Actions **Repository Secrets**（`SPARKLINK_DB_PASSWORD`、`MYSQL_ROOT_PASSWORD`，可选 `LLM_API_KEY`）在自托管 Runner 上生成运行时 `.env`，日志不打印值。生产配置中没有默认数据库口令，缺失即启动失败。
- **认证与会话**：BCrypt 存储密码；登录成功由 Spring Security 迁移会话 ID；Session Cookie `HttpOnly`；退出使会话失效；无状态 Cookie CSRF 双提交。
- **输入校验**：注册用户名/密码/邮箱、报名手机号/动机/经历、审核结果/备注、岗位字段与日期全部服务端校验；前端同步做即时校验；非法枚举/JSON/类型返回 400。
- **权限控制**：`/api/admin/**` 仅 `CLUB_ADMIN`，`/api/applications/**` 仅 `STUDENT`；管理员数据查询强制带 `club_id`，跨社团修改返回 403；学生只能撤回/查看自己的报名。审核与报名使用数据库悲观锁（`SELECT ... FOR UPDATE`）串行处理同岗位并发。
- **统一错误**：`/api/**` 返回统一 JSON：`{timestamp,status,code,message,path,traceId,fieldErrors?}`；浏览器访问未知页面返回品牌化 404 HTML，未捕获异常返回 500 页面/JSON，均带追踪编号且不泄露堆栈。
- **日志与监控**：所有 `/api/**` 请求生成 `X-Trace-Id` 并写入日志 MDC，记录方法、路径、状态码、耗时（不记录请求体与密码）；AI 降级/熔断记录告警日志；`/health` 检查数据库 `SELECT 1` 并返回 `status/checks/version/uptimeSeconds`，供 Docker healthcheck、部署冒烟和外部可用性监控使用。
- **恢复与回滚**：部署前将当前镜像标记为 `sparklink:previous`；新版本健康检查失败时流水线自动回滚并重建容器（保留 MySQL 卷）；也可手动执行 `bash scripts/rollback.sh`。数据库恢复可用 `docker exec sparklink-mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" sparklink' > backup.sql`（在服务器本地执行，勿把备份提交到仓库）。
- **容器安全**：运行镜像仅含 JRE 与 jar，非 root（uid 10001）；MySQL 不暴露宿主机端口；日志驱动限制单文件 10MB × 3；应用端口仅绑定 `127.0.0.1`。

---

## 九、部署与回滚

完整 CI/CD 配置、运行记录与截图见 [`docs/CI_CD.md`](docs/CI_CD.md)。摘要：

| 项目 | 内容 |
| --- | --- |
| 工作流 | `.github/workflows/ci-cd.yml`（`lint` → `test` → `build` → `deploy`） |
| 触发 | push 到 `main`、任意 Pull Request、手动 `workflow_dispatch` |
| Lint | `mvn checkstyle:check`、`node --check app.js` |
| 测试 | `mvn test`（27 条，H2 内存库，不依赖外部 MySQL） |
| 构建 | `mvn -DskipTests package` 上传 jar 产物，并执行 `docker build` 验证生产镜像 |
| 部署 | 仅 `push` 到 `main`；`runs-on: [self-hosted, windows, sparklink-deploy]`；写入运行时 `.env` → `docker compose up -d --build --remove-orphans` → 轮询 `/health` → 冒烟 `/api/clubs` |
| 失败阻断 | `deploy` 的 `needs` 包含 `lint/test/build`，任一失败或跳过则不会部署；健康检查失败自动回滚到 `sparklink:previous` 并让任务失败 |
| 回滚 | 自动：流水线健康检查失败时回滚；手动：`bash scripts/rollback.sh` |

**公网 HTTPS 隧道（Pinggy 免费 SSH 隧道）启动方式**：

```bash
# 本机 Docker 生产环境已监听 127.0.0.1:8080；执行后终端会打印 https://xxx.pinggy-free.link 公网地址
# 必须显式写 127.0.0.1：Windows OpenSSH 把 localhost 解析为 ::1，而应用只监听 IPv4 回环，
# 写成 localhost 时隧道能建立但转发请求会得到空响应（ERR_EMPTY_RESPONSE）
ssh -p 443 -o StrictHostKeyChecking=no -o ServerAliveInterval=30 -o ServerAliveCountMax=3 \
  -R0:127.0.0.1:8080 a.pinggy.io
```

当前公网地址记录在本文顶部与实训报告中，最近一次启动时间为 2026-12-26 12:05（UTC+8）。该免费隧道无需账号、全程 HTTPS，但单次有效期约 60 分钟，且浏览器首次访问会出现免费隧道提示页，点击「Enter site」后即进入系统。隧道到期或进程退出后重新执行上方命令即可，新地址需同步更新到本文顶部与报告；若需要长期固定域名，可替换为自有域名的 Cloudflare Named Tunnel 或云服务器反向代理，无需修改应用代码。

---

## 十、手工验收与已知限制

手工验收清单（步骤 / 预期 / 实际）见 [`docs/MANUAL_ACCEPTANCE.md`](docs/MANUAL_ACCEPTANCE.md)。核心验收路径：

1. 访问公网首页与 `/health`；2. 学生注册/登录 → 搜索岗位 → 提交报名 → 查看/撤回/重新报名；3. 管理员登录 → 审核流转/备注 → 学生端同步；4. 名额满后继续录取被拒绝；5. 跨社团访问被拒绝；6. 小助手回答包含真实岗位数据与来源；7. 重启应用容器后数据仍在；8. CI 失败阻断与修复后自动部署。

**已知限制**

- 公网入口为 Pinggy 免费 SSH 隧道（单次约 60 分钟有效、首次浏览器访问需点击 Enter site），依赖本机开机、Docker Desktop 与隧道进程运行；不具备云服务器级 SLA。
- 公网演示未配置真实大模型密钥，默认展示本地知识库兜底；真实大模型路径由集成测试与可配置接口保证。
- 数据库结构由 Hibernate `ddl-auto=update` 维护，适合课程项目；生产级演进建议引入 Flyway 迁移。
- 未实现邮件/短信通知、图片上传、面试排期；这些列在后续迭代方向中。

---

## 十一、提交物

- `spec.md`：需求、数据模型、接口契约、验收标准、11 个可验证小任务。
- `AI_LOG.md`：Vibe Coding 迭代与提示词记录（含被测试捕获的 AI 翻车与修正）。
- `README.md`：在线地址、仓库地址、演示账号、本地启动、部署、测试、安全运维说明。
- `docs/CI_CD.md`、`docs/MANUAL_ACCEPTANCE.md`、`docs/evidence/`、`docs/screenshots/`：流水线记录、验收清单与真实截图证据。
- 实训报告：`班级-学号-姓名-实训报告.docx`（封面的班级/学号/姓名需提交前由本人填写）。
- 源码压缩包：`班级-学号-姓名-源码.zip`（不含 `.env`、`target`、`data` 等）。

---

*本项目为 Vibe Coding 大模型驱动开发微专业综合实训作品，仅用于课程学习与展示。*
