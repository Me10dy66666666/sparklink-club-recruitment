# 部署与 CI/CD 说明

> 对应工作流：[`.github/workflows/ci-cd.yml`](../.github/workflows/ci-cd.yml)  
> 在线地址：https://kdfar-183-36-200-151.run.pinggy-free.link  
> Git 仓库：<https://github.com/Me10dy66666666/sparklink-club-recruitment>

## 1. 流水线总览

```text
push / PR
   │
   ▼
┌─────────┐   ┌──────────────────────────────┐   ┌────────────────────────────────┐   ┌──────────────┐
│  lint   │──▶│            test              │──▶│             build              │──▶│    deploy    │
│Checkstyle│  │mvn test（27 条，H2 内存库）   │   │mvn package + docker build 验证  │   │main push only│
│node check│  │上传 surefire 报告            │   │上传 sparklink.jar              │   │self-hosted   │
└─────────┘   └──────────────────────────────┘   └────────────────────────────────┘   └──────┬───────┘
                                                                                              │
                                                     ┌────────────────────────────────────────┘
                                                     ▼
                                   生成运行时 .env（来自 GitHub Secrets）
                                   docker tag sparklink:local sparklink:previous
                                   docker compose up -d --build --remove-orphans
                                   轮询 /health → 冒烟 /api/clubs → 成功结束
                                   失败 → 自动回滚 sparklink:previous → 任务标记失败
```

| 项目 | 配置 |
| --- | --- |
| 触发条件 | `push` 到 `main`；任意 Pull Request；`workflow_dispatch` 手动触发 |
| 并发控制 | `concurrency.group = sparklink-${{ github.ref }}`，`cancel-in-progress: false`，避免 main 上多次部署互相覆盖 |
| 权限 | `permissions.contents: read`（最小权限） |
| lint job | Ubuntu + JDK 17 + Node 20：`mvn -B -ntp checkstyle:check`、`node --check src/main/resources/static/app.js` |
| test job | `mvn -B -ntp test`；27 条测试，H2 内存库；`always()` 上传 `target/surefire-reports/`（保留 7 天） |
| build job | `mvn -B -ntp -DskipTests package`、上传 `target/sparklink.jar`、`docker build --build-arg MAVEN_IMAGE=maven:3.9-eclipse-temurin-17 --build-arg JRE_IMAGE=eclipse-temurin:17-jre -t sparklink:<sha7> .` 验证生产镜像可构建（海外托管 Runner 直连 Docker Hub 官方镜像，避开国内镜像源抖动） |
| deploy job | `needs: [lint, test, build]`；`if: github.event_name == 'push' && github.ref == 'refs/heads/main'`；`runs-on: [self-hosted, windows, sparklink-deploy]` |
| 失败阻断 | `deploy` 依赖前三个 job 全部成功；任一 lint/测试/构建失败，`build` 或 `deploy` 直接 skipped，线上保持上一版本；PR 即使全绿也不会部署 |
| 部署方式 | 自托管 Runner 上 `docker compose up -d --build --remove-orphans`；部署前将当前镜像标记为 `sparklink:previous` |
| 部署后校验 | 最多 40 次 × 3 秒轮询 `http://127.0.0.1:8080/health`，要求 `"status":"UP"`；随后冒烟 `/api/clubs` |
| 自动回滚 | 健康检查失败时：`docker tag sparklink:previous sparklink:local` → `docker compose up -d --no-build --force-recreate app` → 再次健康检查；无论回滚是否健康，当前 job 都抛出错误标记失败 |
| 手动回滚 | `bash scripts/rollback.sh`（保留 MySQL 命名卷，只替换应用容器镜像） |

## 2. 密钥与运行时配置

- 仓库内只有 [`.env.example`](../.env.example)，全部为占位符；`.env` 被 `.gitignore` 与 `.dockerignore` 双重排除。
- GitHub Repository Secrets（已配置，值不在仓库中）：
  - `SPARKLINK_DB_PASSWORD`：MySQL `sparklink` 业务账号口令
  - `MYSQL_ROOT_PASSWORD`：MySQL root 口令
  - `LLM_API_KEY`（可选，当前未配置，保持本地知识库兜底）
- deploy job 在自托管 Runner 上把 Secrets 写入 Runner 工作目录的 `.env`（ASCII、无 BOM、被 git 忽略），随后 `docker compose` 读取。日志不 `echo` 口令，GitHub 对 Secrets 也做掩码。
- 应用容器只从环境变量读取 `SPARKLINK_DB_URL/USERNAME/PASSWORD`、`LLM_*`；前端静态资源中不含任何密钥。
- `application-prod.yml` 不含默认数据库口令，缺失环境变量时应用拒绝启动。

## 3. 自托管 Runner 说明

- 名称：`sparklink-local-deploy`；标签：`self-hosted`、`Windows`、`X64`、`sparklink-deploy`。
- 作用：GitHub 托管 Runner 无法访问本机 Docker Desktop，故只有 `deploy` job 使用自托管 Runner；lint / test / build 仍在 GitHub 托管 Runner 完成。
- 安全边界：`deploy` 仅在 `push` 到 `main` 且 lint/test/build 全绿时触发；不会在来自 Fork 的 Pull Request 上运行自托管代码；Secrets 只在 deploy 步骤注入。
- 部署目录：Runner `_work/sparklink-club-recruitment/sparklink-club-recruitment`（`actions/checkout` 自动检出）。
- 网络注意：Runner 机器的用户级 git 配置曾指向一个已停止的本机代理（`http.proxy=127.0.0.1:7897`），且本地 DNS 对 github.com 的解析时好时坏，导致运行 #5 在 deploy 的 `Checkout source` 步骤失败（`Failed to connect to github.com:443 over proxy 127.0.0.1`）。已在 deploy job 中通过 `GIT_CONFIG_COUNT/KEY/VALUE` 环境变量仅对该 job 清空代理，并用 `http.curloptResolve` 固定一个实测可达的 GitHub 接入 IP；不修改机器全局配置，也不影响 GitHub 托管 Runner 上的 lint/test/build。

## 4. 失败阻断与修复记录（真实运行）

### 4.1 失败运行：截止日缺陷被 CI 测试拦截

- **运行链接**：https://github.com/Me10dy66666666/sparklink-club-recruitment/actions/runs/51829693887
- **触发提交**：包含完整项目代码、27 条测试与工作流，但 `Recruitment.isAccepting` 仍只判断 `status == OPEN`，忽略 `deadline`。
- **期望结果**：`lint` 通过，`test` 失败（`RecruitmentTest`、`ApiQaServiceTest`、`ApiIntegrationTest` 共 6 处断言失败），`build` 与 `deploy` 被跳过，线上继续运行上一版本。
- **实际结果**：`lint` 成功；`test` 失败（27 条测试中 5 条失败）；`build` 与 `deploy` 均显示 skipped（灰色）。GitHub 页面 Annotations 提示 `test: Process completed with exit code 1`。因 `deploy` 被跳过，本次推送没有改动线上容器；失败运行页面与 job 详情见下方截图及 `docs/evidence/ci-failure-test-log.txt`。
- **截图**：`docs/screenshots/10-ci-failed.png`

```text
RecruitmentTest.openRecruitmentAfterDeadlineMustNotAcceptApplications:32
Expecting value to be false but was true
Tests run: 27, Failures: 6, Errors: 0, Skipped: 0
```

### 4.2 修复与恢复：重新提交后自动部署成功

- **修复提交**：`fix: 招新岗位补充截止日校验并修复过期岗位推荐`
- **运行链接**：https://github.com/Me10dy66666666/sparklink-club-recruitment/actions/runs/51830897022
- **关键时间点与结果**：`lint` 2026-12-26 02:41:48–02:42:02（14s）→ `test` 02:42:08–02:42:46（38s，27/27 通过）→ `build` 02:42:51–02:43:54（1m3s，jar + Docker 镜像构建）→ `deploy` 02:43:57–02:44:24（27s：写入 .env、标记 `sparklink:previous`、`docker compose up -d --build` 重建 `sparklink-app`、`/health` 返回 `UP`、`/api/clubs` 冒烟返回 2100 字节）→ 总耗时 2m43s，运行结论 Success。
- **截图**：`docs/screenshots/11-ci-success.png`
- **线上验证**：`/health` 返回 `200`、`status=UP`、`checks.database=UP`；公网首页、演示账号、招新小助手兜底回答可用。部署日志节选见 `docs/evidence/ci-deploy-success-log.txt`。

### 4.3 补充：首次部署时被脚本细节拦下的一次真实失败

修复截止日后的运行（<https://github.com/Me10dy66666666/sparklink-club-recruitment/actions/runs/51830041556>）中，`lint`、`test`（27/27）、`build` 全部成功，但 `deploy` 失败在健康检查等待循环的第一步：

```text
Container sparklink-app Started
curl.exe : curl: (52) Empty reply from server
    + CategoryInfo : NotSpecified: (curl: (52) Empty reply from server:String) [], RemoteException
    + FullyQualifiedErrorId : NativeCommandError
##[error]Process completed with exit code 1.
```

- **原因**：应用刚启动时第一次 `/health` 尚未就绪是正常现象；但 Windows PowerShell 5.1 在 `$ErrorActionPreference = 'Stop'` 下，会把重定向到 `$null` 的原生命令 stderr 当成终止错误，导致重试循环在第一次尝试时就退出，应用实际上随后已健康启动（`sparklink-app Up (healthy)`，`/health status=UP`）。
- **修复**：deploy 与 smoke 步骤改用 `$ErrorActionPreference = 'Continue'`，所有外部命令显式检查 `$LASTEXITCODE` 并在失败时 `throw`，循环重试逻辑不再被 stderr 打断。
- **结果**：该修复提交触发的新运行（见 4.2）四阶段全部通过并完成自动部署。这次失败也被保留为真实 CI/CD 排障记录，而不是删除重跑。

### 4.4 回滚机制与演练

- 自动回滚逻辑已写入 deploy 步骤（见工作流）：新镜像健康检查失败时自动切回 `sparklink:previous`，并让运行失败以提示“已回滚”。
- 手动回滚脚本：`scripts/rollback.sh`。
- 演练记录：2026-12-26 02:59:47–02:59:56（UTC+8）在 Docker Compose 生产环境执行 `bash scripts/rollback.sh`：将 `sparklink:previous` 重新标记为 `sparklink:local`，`docker compose up -d --no-build --force-recreate app` 重建应用容器（MySQL 容器与 `sparklink_mysql_data` 卷保持运行）；等待约 9 秒后 `/health` 返回 `status=UP, checks.database=UP`，回滚演练成功。演练后应用仍通过公网 HTTPS 正常访问。

## 5. 公网访问与 HTTPS

- 本机 Docker Compose 生产环境监听 `127.0.0.1:8080`（仅本机回环，不直接暴露数据库）。
- 使用 Pinggy 免费 SSH 反向隧道暴露 HTTPS 公网地址（2026-12-26 12:05 UTC+8 重启）：

```bash
ssh -p 443 -o StrictHostKeyChecking=no -o ServerAliveInterval=30 -o ServerAliveCountMax=3 \
  -R0:127.0.0.1:8080 a.pinggy.io
```

- 说明：回环转发目标必须写成 `127.0.0.1:8080`。Windows OpenSSH 会把 `localhost` 优先解析为 `::1`，应用容器只绑定 IPv4 回环，此时隧道虽显示建立成功，但真实请求会被重置为空响应；改成显式 IPv4 后恢复正常。

- 当前公网地址：https://kdfar-183-36-200-151.run.pinggy-free.link；`/health` 公网验证：HTTP 200，`{"status":"UP","service":"sparklink","version":"1.0.0","checks":{"database":"UP","ai":"FALLBACK_ONLY"}}`（截图为真实浏览器访问公网 `/health`）。
- 说明：该免费隧道无需账号、全程 HTTPS，但单次有效期约 60 分钟，浏览器首次访问需点击免费提示页的「Enter site」（会写入 Cookie，之后直接进入应用）；curl 等非浏览器客户端直接拿到应用响应。隧道到期后重跑命令会得到新 URL，需要同步更新 README 顶部与实训报告。它是“真实公网可达”的演示入口，不等同于带 SLA 的云托管；长期运行可改为自有域名 Cloudflare Named Tunnel 或云服务器 + 反向代理（应用无需修改，继续监听 8080 即可）。
- 补充：最初尝试 `cloudflared tunnel --url ...` 时，Cloudflare 快速隧道分配接口返回 `429`（共享出口限流），因此最终采用 Pinggy SSH 隧道；两种方式都只是主机侧入口，不影响应用与 CI/CD。
- 由于经反向代理，`server.forward-headers-strategy=native` 使容器能识别 HTTPS 与客户端协议；Session Cookie 与 CSRF 在同源 HTTPS 下工作正常。

## 6. 本地复现部署 / 回滚

```bash
# 1) 本地构建并启动（需 Docker Desktop）
cp .env.example .env    # 修改数据库口令
bash scripts/deploy-local.sh

# 2) 冒烟验证
bash scripts/smoke-test.sh http://127.0.0.1:8080

# 3) 回滚到上一版本镜像（保留数据卷）
bash scripts/rollback.sh

# 4) 查看状态与日志
docker compose ps
docker compose logs --tail=100 app
```

## 7. 备份与数据持久化

- MySQL 数据保存在 Docker 命名卷 `sparklink_mysql_data`；`docker compose down`、重建应用镜像、重启容器均不删除数据。
- 仅 `docker compose down -v` 或 `docker volume rm sparklink_mysql_data` 会清空数据（重置演示环境时使用）。
- 备份示例（在服务器本地执行，产物不要提交到仓库）：

```bash
docker exec sparklink-mysql sh -c 'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction sparklink' > backup-$(date +%Y%m%d).sql
```

恢复示例：`docker exec -i sparklink-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" sparklink' < backup-YYYYMMDD.sql`
