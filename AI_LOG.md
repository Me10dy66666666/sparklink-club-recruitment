# AI_LOG · Vibe Coding 迭代与提示词记录

> 项目：星火招新 SparkLink（高校社团招新与智能问答平台）  
> 方向：校园服务 · 社团招新  
> AI 编程工具：WorkBuddy（Agent 模式，模型 DeepSeek-V4.1-Flash）  
> 记录方式：每轮先写目标提示词，再记录 AI 输出、我的判断（采纳 / 修改 / 放弃及原因）、测试或运行证据。提示词为当轮任务指令的摘要，保留了约束、上下文与迭代关系。

---

## 第 1 轮：需求收敛与 spec 先行

**时间**：2026-12-26 01:45–01:55

**提示词（摘要）**

> 选择「社团招新」为项目方向，先不要写业务代码。请阅读《实训任务书》和《实训报告模板》，用 Java 技术栈（Spring Boot + MySQL + Docker + GitHub Actions）设计一个能真正上线、能跑通 CI/CD 的轻量 Web 产品。要求：至少 3 个核心功能形成闭环 + 1 个亮点（接入问答 Agent，含失败/超时兜底）；先产出 `spec.md`，包含目标用户与痛点、角色权限矩阵、数据模型、接口契约、验收标准（Given/When/Then）和不少于 6 个可验证小任务；密钥只能来自环境变量，提供 `.env.example`；同步初始化 `.gitignore`、`pom.xml`、Checkstyle 与 `.env.example`。

**AI 输出**

- 产品命名「星火招新 SparkLink」，定位为“学生社团招新报名与智能问答平台”。
- `spec.md`：3 个核心闭环（浏览与报名、审核状态机与名额控制、岗位管理）+ 亮点（招新小助手），11 个可验证任务（T1–T11）。
- 数据模型：`users`、`clubs`、`recruitments`、`applications`（唯一约束 `recruitment_id + applicant_id`）。
- 给出 50 余个接口/字段约定与统一错误结构 `{status, code, message, path, traceId, fieldErrors}`。
- 脚手架：Spring Boot 3.2.5、Java 17、Maven、Checkstyle、H2（测试/本地）+ MySQL（prod）、`.gitignore` 忽略 `.env`。

**我的判断与处理**

- **采纳**：三段式业务闭环、状态机（`PENDING → INTERVIEW → ACCEPTED/REJECTED`，学生 `WITHDRAWN`，撤回后复用记录重新提交）、JWT 改为 **Session + CSRF**（更适合同源 SPA，前端无需保存令牌，降低 XSS 窃取风险）。
- **修改**：AI 最初建议社团使用 emoji 作为图标；考虑不同系统渲染不一致且项目规范不鼓励 emoji，改为**单字徽章**（如“吉”“码”）配合主题色，视觉更统一；将“平台管理员”角色砍掉，只保留 `STUDENT` 与 `CLUB_ADMIN`，避免演示账号过多、权限矩阵膨胀。
- **放弃**：暂不做图片上传、面试排期、邮件通知，写入非目标，保证先把闭环做完整。
- **验证**：`git log` 首个提交 `de9f286 docs: 初始化项目规格、环境模板与构建配置`。

---

## 第 2 轮：后端领域模型、接口与测试（AI 翻车 #1：截止日规则遗漏）

**时间**：2026-12-26 01:55–02:10

**提示词（摘要）**

> 按 `spec.md` 实现 Spring Boot 后端：实体与 JPA 仓库（悲观锁保护名额审核）、注册登录（BCrypt + Spring Security Session + CSRF Cookie）、社团/岗位查询筛选、学生报名/撤回/重新报名、管理员岗位 CRUD 与审核状态机、名额上限、社团间数据隔离、统一异常与 404/500 页面、`/health`、种子数据（8 社团、13 岗位、10 账号、6 条报名）。先补测试覆盖：截止日规则、注册登录、报名生命周期、名额控制、越权隔离、错误页。每个业务规则都要有测试证明，不接受“看起来对”。

**AI 输出**

- 50 个主源文件：实体、仓库、DTO、服务、控制器、安全配置、统一异常、TraceId 过滤器、`DataSeeder`。
- 测试 27 条（`RecruitmentTest`、`ApiIntegrationTest` 等）。
- 种子数据中特意放了一个“状态 OPEN 但截止日为 3 天前”的「寒假吉他打卡营」，以及一个 `CLOSED` 的岗位。

**测试捕获的 AI 翻车（真实失败记录）**

第一次运行 `mvn -Dtest=RecruitmentTest test`，4 条中 1 条失败：

```text
[ERROR] Tests run: 4, Failures: 1, Errors: 0, Skipped: 0
[ERROR] RecruitmentTest.openRecruitmentAfterDeadlineMustNotAcceptApplications:32
Expecting value to be false but was true
```

原因：AI 生成的 `Recruitment.isAccepting(LocalDate today)` 只写了 `return status == RecruitmentStatus.OPEN;`，**完全忽略了 `deadline` 参数**，与它自己写的 Javadoc 注释都矛盾。继续跑全量测试时又连带暴露：

```text
[ERROR] AiQaServiceTest.deadlineQuestionOnlyListsAcceptingRecruitments:52
[ERROR] AiQaServiceTest.zeroBasisQuestionUsesRealRequirementsAndCitesGuitarClub:43
[ERROR] ApiIntegrationTest.publicCatalogAndHealthWork:71  expected: 2L but was: 3L
[ERROR] ApiIntegrationTest.studentApplicationLifecycleWorks:218  Status expected:<409> but was:<201>
```

即：过期岗位仍然出现在“正在招新”列表与 AI 截止提醒里、`openRecruitmentCount` 多 1、`/api/applications` 对过期岗位返回 201 而不是 409。完整日志见 [`docs/evidence/local-test-failure-deadline.txt`](docs/evidence/local-test-failure-deadline.txt)。

**修复过程**

1. 将 `isAccepting` 改为 `status == OPEN && !deadline.isBefore(today)`（截止日当天仍可报名）。
2. 修复 `deadlineText` 对负数天数输出“今天截止”的次生问题（改为“已截止”）。
3. 这次失败没有“只改测试让它变绿”，而是保留测试并修复业务逻辑；该失败提交也被推送到 GitHub，由 Actions 的 `test` job 真实复现并阻断了部署（见[CI 失败记录](docs/CI_CD.md)与第 5 轮）。
4. 修复后 `mvn test`：27 条全部通过。

**我的判断与处理**

- **采纳**：状态机、名额校验、`SELECT ... FOR UPDATE` 悲观锁、统一异常结构。
- **修改**：取消测试对固定日期数量的假设，种子数据设计为 13 个岗位（12 OPEN 中 1 个已过期、1 个 CLOSED），测试断言“可报名 = 11”。
- **收获**：AI 会把注释写得比实现更正确；必须让测试直接断言业务不变量，而不是相信描述。

---

## 第 3 轮：招新小助手 Agent 与降级策略（AI 翻车 #2：检索误命中）

**时间**：2026-12-26 02:10–02:18

**提示词（摘要）**

> 实现招新问答 Agent：服务端只读检索社团与岗位，拼接受控上下文，再调用 OpenAI 兼容 `/chat/completions`；要求：未配置 `LLM_API_KEY` 时本地知识库兜底；HTTP 非 2xx、超时、空响应都要在同一次请求内降级；连续失败达到阈值后熔断若干秒；同一会话 1 分钟限流（429）；返回 `mode/sources/suggestions/latencyMs/fallbackReason`；绝对不能在日志或响应里输出密钥。用本地 Mock HTTP Server 写测试覆盖成功、500、超时、熔断、限流。

**AI 输出**

- `AiQaService`（检索 + 提示词 + 兜底生成 + 熔断）、`LlmClient`（Java `HttpClient`，连接/读取超时可配）、`RateLimitService`（会话滑动窗口）、`AiController`。
- 测试 `AiQaServiceTest`（8 条）、`AiLlmIntegrationTest`（4 条，Mock LLM）、`AiRateLimitTest`（1 条）。
- 初始检索评分：`关键词命中 +5`、`相邻二元组命中 +1`、`score > 0 即视为匹配`。

**测试与联调捕获的问题（真实失败记录）**

1. **无关问题误推荐**：`AiQaServiceTest.unrelatedQuestionFallsBackToNearestOpenRecruitments` 失败——用户问“食堂今天午饭吃什么？”，AI 却回答“和你的问题最相关的是微光支教协会……”。排查发现：社团联系方式里有“招新摊：食堂前广场”，二元组“食堂”命中 +1，分数大于 0 就被当成匹配；同时该误命中把过期岗位「寒假吉他打卡营」排到了吉他社问题的最前面。
2. **岗位搜索被社团标签污染**：`ApiIntegrationTest.publicCatalogAndHealthWork` 期望 `category=TECH&q=全栈` 命中 1 条，实际 2 条——`RecruitmentService` 把整个社团的 tags 都拼进了每条岗位的搜索文本，导致“产品与视觉设计组”也被“全栈”命中。
3. **过期岗位推荐**：翻车 #1 同时污染了兜底答案。修复截止日规则后，零基础问题正确命中「木吉他入门班 · 新手体验营」，截止问题只列可报名岗位。

**修复过程（AI 输出与我的处理）**

- **修改检索阈值**：不信任“命中 1 个二元组就算相关”，引入 `MIN_MATCH_SCORE = 3`；只有关键词/完整短语命中才进入匹配，单字面巧合被过滤。
- **补充停用二元组**：加入“今天/明天/周末/活动/午饭/食堂/一下”等泛化词，降低生活化提问的偶然得分。
- **无匹配时的上下文选择**：不再按“带噪分数”取前 5，而是按**截止日最近的仍在招岗位**提供上下文，保证 LLM 与兜底看到的是最新可报名信息，而不是误命中项。
- **岗位搜索精确化**：从岗位搜索文本中移除社团级 tags，只保留岗位标题、介绍、要求、社团名称与分类；社团广场搜索仍保留 tags，符合用户预期。
- **测试断言更新**：将零基础用例的预期要求文本从“零基础友好”校准为实际命中的入门班要求“无需任何基础”（先核对数据再改断言，而不是反过来）。
- **结果**：`mvn test` 27 条全部通过，包括 Mock LLM 的 200 / 500 / 超时 / 熔断 / 限流。

**我的判断与处理**

- **采纳**：检索增强 + 本地兜底 + 熔断 + 来源引用；返回 `mode` 与 `fallbackReason` 让用户知道答案是怎么来的。
- **放弃**：不在服务端持久化聊天记录（课程项目无需聊天历史，减少隐私数据面）；前端只在内存保留会话消息。
- **注意**：日志只记录失败原因（`timeout`/`http_500`/`empty_response`），绝不打印 API Key 或完整请求头。

---

## 第 4 轮：前端页面与真实浏览器联调

**时间**：2026-12-26 02:08–02:23

**提示词（摘要）**

> 为星火招新实现响应式单页前端（原生 JS，无构建步骤，由 Spring Boot 托管）：首页、社团广场、社团详情、招新岗位、招新小助手、我的报名、社团工作台、404；视觉要有校园海报感，不要模板化的“AI 味”界面；所有动态内容必须转义防 XSS；不要内联脚本/样式（适配 CSP）；用真实浏览器（Chrome + Playwright）跑通注册→报名→撤回→重新报名→管理员审核→发布/关闭/删除岗位，并检查移动端 390px 无横向溢出、控制台无报错。

**AI 输出与联调中发现并修正的问题**

| 问题 | 现象 | 根因 | 修正 |
| --- | --- | --- | --- |
| 表单字段读取为空 | 浏览器注册/发布岗位时提示“请输入岗位名称” | `form.title` 命中了 `HTMLElement.title` 属性而非 `<input name="title">` | 统一改为 `form.elements.title.value` 等 |
| 状态筛选出现英文枚举 | 管理台筛选条显示 `INTERVIEW 0`、`ACCEPTED 0` | 标签取自“当前报名列表里出现的状态”，计数为 0 时取不到 | 用 `/api/meta` 的状态字典 + 本地兜底文案映射 |
| 桌面端 15px 横向滚动 | `scrollWidth 1455 > clientWidth 1440` | 倾斜放大的跑马灯超出视口 | `html { overflow-x: clip; }`，复测 `1440/1440` |
| 移动端海报堆叠遮挡 | 390px 下三张海报互相压住 | 绝对定位在窄屏重叠 | ≤460px 隐藏第三张，前两张错位排布，复测 390/390 |
| AI 区块标签不可见 | 深色卡片上白色 `.chip-soft` 文字白底白字 | 继承了 `color: var(--paper)` | 为 `.promo-chat .chip-soft` 指定浅底深字 |
| 主标题单字换行 | “里。”被挤到第三行 | 82px 标题 + 高亮块宽度超出左栏 | 标题精简为“把热爱，/招进同一束光。”并校验 1440/390 两档 |

**真实浏览器验证结果（Playwright + 本机 Chrome，节选）**

```text
registered & logged in as 测试同学 flow2527138
filtered jobs 1
my applications 1 | first status: 待审核
after withdraw first status: 已撤回
reapply prefill phone: 13812345678 | title: 重新提交报名
after reapply first status: 待审核
admin stats 3,5,5,0
contains other club data? false
review toast/status: 面试中,待审核,待审核,待审核
admin jobs after create: 4 -> 5
new job chip after close: 已关闭
admin jobs after delete: 4
ISSUES []
```

**我的判断与处理**

- **采纳**：纸张底色 + 粗黑描边 + 硬阴影的校园海报视觉；单字徽章与 8 套主题色；“先看详情再报名”的弹窗链路；来源可点击跳转。
- **修改**：首页文案与 AI 预览从“静态示例”改为取真实数据库中的岗位（避免展示写死数据）；登录弹窗加入演示账号一键登录，方便现场 5 分钟演示。
- **验证**：桌面 1440×920 与移动 390×844 两档检查，无控制台错误、无失败请求、无横向溢出；截图见 `docs/screenshots/`。

---

## 第 5 轮：容器化、上线与真实 CI/CD（含失败阻断与恢复）

**时间**：2026-12-26 02:18–03:05

**提示词（摘要）**

> 把系统容器化：多阶段 Dockerfile（Maven 构建 + JRE 17 非 root 运行）、Docker Compose（app + MySQL 8 + 命名卷 + healthcheck）。编写 GitHub Actions：push/PR 自动 lint、测试、构建镜像；仅 main 分支且前三阶段全部通过才自动部署到自托管 Runner；部署前保留上一版本镜像，健康检查失败自动回滚并让流水线失败。要求所有敏感信息来自环境变量或 GitHub Secrets，不进入仓库。配置真实公网 HTTPS 访问，并保留失败与修复的真实运行记录。

**遇到并解决的问题**

| 问题 | 现象 | 排查与处理 |
| --- | --- | --- |
| 本机已有环境变量冲突 | 本地 `mvn spring-boot:run` 启动失败：`Driver org.h2.Driver claims to not accept jdbcUrl, jdbc:mysql://localhost:3306/ai_customer_service...` | 机器上另一个项目设置了全局 `DB_URL`，被 `${DB_URL:...}` 占位符优先读取；将本项目变量统一改名为 `SPARKLINK_DB_URL / SPARKLINK_DB_USERNAME / SPARKLINK_DB_PASSWORD / SPARKLINK_DB_DRIVER`，彻底隔离 |
| Docker 构建卡住 | `resolve image config for docker.io/docker/dockerfile:1` 长时间无响应 | Dockerfile 顶部 `# syntax=docker/dockerfile:1` 触发从 Docker Hub 拉取前沿构建器（当前网络不可达）；删除该注释，改用内置前端后构建成功 |
| 流水线真实失败 | 提交带截止日缺陷的版本（测试已断言正确行为）→ Actions `test` 失败，`build/deploy` 跳过 | 修复 `isAccepting` 后重新提交，同一工作流全绿并自动部署；失败与成功记录均保留在 GitHub Actions（见下表） |
| 自动部署凭据 | GitHub 托管 Runner 无法访问本机 Docker | 在仓库注册自托管 Windows Runner（标签 `self-hosted, windows, sparklink-deploy`）；数据库口令写入 GitHub Repository Secrets，在 Runner 上生成被忽略的 `.env`；部署任务只允许 `push` 到 `main`，PR 不触发 |
| 回滚缺少上一版本 | 直接覆盖 `sparklink:local` 无法回退 | 部署前先 `docker tag sparklink:local sparklink:previous`；健康检查失败自动回滚，另提供 `scripts/rollback.sh` |
| Cloudflare 快速隧道 429 | `cloudflared tunnel --url` 返回 `quick tunnel provisioning failed with status 429` | 共享出口被限流；改用 Pinggy 免费 SSH 反向隧道（HTTPS，60 分钟有效），并如实写入 README 与报告 |
| 部署脚本被 PowerShell 误杀 | 首次自动部署运行 51830041556 中 lint/test/build 全绿，deploy 在第一次 `curl` 重试时抛 `NativeCommandError` 退出；容器随后实际健康 | PowerShell 5.1 在 `ErrorActionPreference=Stop` 下把重定向 stderr 当终止错误；改用 `Continue` + 显式检查 `$LASTEXITCODE`，重新提交后部署成功 |

**真实运行记录**

| 记录 | 工作流运行 | 结果 |
| --- | --- | --- |
| 首次主分支运行（缺陷版本） | https://github.com/Me10dy66666666/sparklink-club-recruitment/actions/runs/51829693887 | `lint` 通过；`test` 失败：27 条测试中 5 条失败（`RecruitmentTest`、`AiQaServiceTest`、`ApiIntegrationTest`）；`build`、`deploy` 被跳过，线上仍为上一版本 |
| 修复后主分支运行 | https://github.com/Me10dy66666666/sparklink-club-recruitment/actions/runs/51830897022 | `lint → test（27/27）→ build（jar + Docker 镜像）→ deploy（自托管 Runner 构建并启动、/health UP）` 全部通过 |
| 失败截图 | `docs/screenshots/10-ci-failed.png` | 红色失败步骤与跳过状态 |
| 成功截图 | `docs/screenshots/11-ci-success.png` | 四个任务全绿，含部署日志 |

**我的判断与处理**

- **采纳**：`needs` 依赖链、仅 main 自动部署、Secrets 注入、部署前打回滚标签、部署后 `/health` 轮询与冒烟、失败自动回滚。
- **修改**：GitHub 托管 Runner 跑 lint/test/build，只有 deploy 用自托管 Runner，避免公开仓库的 Fork PR 直接占用本机执行任意代码（同时 deploy 仅在 main push 时触发）。
- **放弃**：不把 `.env` 放到仓库或 Runner 工作目录中提交；不将公网隧道写进流水线（免费隧道 URL 每次变化，由主机侧进程维护，文档如实说明其 60 分钟有效期与首次 Enter site 提示）。
- **验证**：真实公网访问首页、`/health`、登录与 AI 问答；`docker compose restart app` 后报名/审核数据仍在（MySQL 卷持久化）。

---

## 第 6 轮：文档与实训报告

**时间**：2026-12-26 03:05–03:40

**提示词（摘要）**

> 基于真实仓库、真实运行记录与截图，按《实训报告模板》完成实训报告：不得伪造截图或 CI 记录；补齐 README、CI/CD 说明、手工验收清单；对未提供的信息（班级、学号、姓名）保留清晰的【待填】占位；将源码打包为 zip 并排除 `.env`、`target`、`data` 等文件。

**AI 输出与我的处理**

- **采纳**：按模板逐项填写系统线上地址、Git 仓库、演示账号、功能表、需求完成表、架构图、Vibe Coding 记录、测试表、部署与 CI/CD 记录、安全运维、问题与解决、自评；截图均取自实际系统和真实 GitHub Actions 页面。
- **修改**：自评分数保守给出并写明扣分点（如公网入口为隧道、未配置真实大模型密钥）；将“已知限制”如实写入报告与 README。
- **待人工完成**：封面班级、学号、姓名、同组成员、指导教师、提交日期，以及提交前按“班级-学号-姓名”重命名报告与源码 zip。

---

## 第 7 轮：公网隧道复测、交付物整理与实训报告

**时间**：2026-12-26 11:20–12:30

**提示词（摘要）**

> 继续完成实训交付：确认 Docker 生产环境、公网地址与演示账号可用；按《实训报告模板》生成可提交的实训报告（含 7 处真实截图）；打包源码 zip（排除 `.env`、`target`、`data` 等）；不要把班级、学号、姓名等未知信息编造出来。

**AI 输出与我的处理**

- **复测发现**：8 小时前启动的 Pinggy 免费隧道已过期（域名无法解析）；按 README 原命令 `-R0:localhost:8080` 重建后，提示页可以打开，但点击「Enter site」后的真实请求返回 `ERR_EMPTY_RESPONSE`。
- **排查**：本地 `http://127.0.0.1:8080/health` 正常；查看 SSH 统计发现只有客户端上行字节（RB 增长）、几乎没有回传（SB≈0），说明远端转发没有连上本机目标。Windows OpenSSH 会把 `localhost` 解析为 `::1`，而 Docker 端口映射只监听 IPv4 回环 `127.0.0.1:8080`，两者不匹配。
- **修正**：改为 `-R0:127.0.0.1:8080` 重新建立隧道，得到新 HTTPS 地址；通过真实 Chrome 点击提示页后重拍线上首页与 `/health` 截图（`docs/screenshots/01-home.png`、`07-health-public.png`）；用脚本经公网验证 `/health` 返回 `UP`、`student / Student@123` 登录成功、招新小助手「零基础可以加入吉他社吗？」返回 `FALLBACK` 且来源为木吉他入门班。
- **同步**：README、`docs/CI_CD.md`、`docs/MANUAL_ACCEPTANCE.md` 的公网地址与隧道命令更新为当前值；报告中的班级/学号/姓名等个人信息保留占位符，由本人填写后再按规范重命名。
- **补记（运行 #5）**：更新文档后推送的提交 1fb3282 在 deploy 的 `Checkout source` 步骤失败，日志为 `Failed to connect to github.com:443 over proxy 127.0.0.1`——机器上残留的全局 git 代理已停止，且本地 DNS 解析的 GitHub 地址不可达。修复：在 deploy job 上以 `GIT_CONFIG_*` 环境变量局部清空代理，并用 `http.curloptResolve` 固定实测可达的接入 IP（不改机器全局配置，也不影响 lint/test/build），重新提交后流水线全绿。
- **补记（运行 #6）**：运行 #6 的 lint、test 通过，但 build 的 `docker build` 步骤在 43 秒后失败——GitHub 托管 Runner 位于海外，拉取 Dockerfile 默认的国内镜像源 `docker.m.daocloud.io` 不稳定（同一工作流 4 分钟前的运行 #5 构建成功）。修复：build job 显式传入 `--build-arg MAVEN_IMAGE=maven:3.9-eclipse-temurin-17 --build-arg JRE_IMAGE=eclipse-temurin:17-jre` 使用官方基础镜像，本地与自托管部署仍保留国内源默认值。
- **教训**：隧道“进程存活”不等于“链路可用”，应直接验证业务请求；跨平台回环地址要写死 `127.0.0.1` 而不是 `localhost`；本机代理、DNS 与镜像源都是 CI 的外部依赖，应做 job 级隔离与可覆盖配置，而不是依赖环境全局状态。

---

## 附：被测试捕获的 AI 翻车清单（汇总）

| 编号 | 翻车内容 | 捕获方式 | 证据 | 修正提交 |
| --- | --- | --- | --- | --- |
| 1 | `isAccepting` 只判断状态忽略截止日，导致过期岗位仍可报名、AI 仍推荐、计数错误 | JUnit 单元测试 + 集成测试 + CI `test` job | `docs/evidence/local-test-failure-deadline.txt`、`docs/screenshots/09-test-failure.png`、CI 失败运行 | 重新提交的截止日修复 |
| 2 | 检索把“食堂”等生活词的二元组误当匹配，向无关问题推荐社团/过期岗位 | 集成测试 `unrelatedQuestionFallsBackToNearestOpenRecruitments` | `docs/evidence/ai-test-failures.txt` | 阈值 + 停用词 + 上下文兜底 |
| 3 | 岗位搜索拼入社团 tags，`q=全栈` 返回 2 条 | 集成测试 `publicCatalogAndHealthWork` | 同上 | 搜索字段精确化 |
| 4 | 前端 `form.title` 取到 DOM 属性导致发布岗位校验恒失败 | Playwright 真实浏览器联调 | 联调记录、修复后全流程回归 | 前端 `form.elements` 修复提交 |
| 5 | 容器构建被 `# syntax=docker/dockerfile:1` 卡住 | 本地 `docker compose build` | 构建日志与修复提交 | 移除 syntax 指令 |
