# Rapartment（丛寓）

> 长租公寓租赁平台的后台管理端 + AI 合同审核独立进程。
> 项目以「可复现的工程链路」为目标：每条后端能力都从接口入口验到落库/回源，配套可重跑的验收脚本与相对性能数据。

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.1-6DB33F?logo=springboot&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0%20GA-6DB33F?logo=spring&logoColor=white)
![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vue.js&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)
![Docker](https://img.shields.io/badge/Docker%20Compose-6%20services-2496ED?logo=docker&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)

> **交付范围**：B 端后台 + AI 合同审核链（`web-admin` / `ai` / `frontend` 四页），六服务 Docker Compose 一键起。
> C 端移动端不在本次交付内，见 [Roadmap](#roadmap)。

---

## 目录

- [核心亮点](#核心亮点)
- [系统架构](#系统架构)
- [技术栈](#技术栈)
- [快速开始](#快速开始)
- [页面预览](#页面预览)
- [接口概览](#接口概览)
- [验收与测试](#验收与测试)
- [实测数据](#实测数据)
- [关键设计决策](#关键设计决策)
- [项目结构](#项目结构)
- [已知限制](#已知限制)
- [Roadmap](#roadmap)
- [文档与素材](#文档与素材)

---

## 核心亮点

| # | 能力 | 关键实现 |
|---|---|---|
| b1 | 房源详情聚合 + 缓存三件套 | `GET /admin/room/detail` 固定 6 次查询（列表页 3 次）、Java 装配 VO；空值缓存防穿透（`__NULL__`，60s）、基础 TTL 30min + 0~9min 随机抖动防雪崩、上下架更新后删缓存。数据见 [b1-results.md](deploy/jmeter/b1-results.md) |
| b2 | JWT + Redis 登录链 | 图形验证码存 Redis 5min；口令 MD5 → BCrypt；签发 1 年 JWT，登录态以 `admin:token:<uid>`（24h）为准，登出先比对再删，旧 token 立即 305；JUnit 两用例 |
| b3 | 租约状态机 + 定时任务幂等 | 7 态枚举 + `@Transactional` 先校验再入库；`@Scheduled` 条件更新扫到期，重复执行第二次影响 0 行 |
| b4 | 枚举转换 + 两表聚合 | 自定义 `ConverterFactory` 接住 `?type=1` 这类数字码；MyBatis `resultMap` + `<collection>` 聚合属性与属性值（`/admin/attr/list`） |
| b5 | AI 合同审核链 | 上传白名单 `pdf/docx/md/txt` ≤10MB，对象进私有桶 `contract/` + `contract_file` 登记；按后缀走 POI / PDFBox / 直读抽取；`clause-rules.yml` 11 条风险规则 + `ClauseRetriever`；**置信度按「ruleId 命中且原文可回指」计算**而非模型自报；成败均写 `contract_review`，失败原因串整条 cause 链；SSE 流式输出（stage / delta / done / error） |
| b6 | MCP 工具化 | `spring-ai-starter-mcp-server-webmvc` 与 `/ai/**` 共用 8081：`GET /sse` 建流、`POST /mcp/message` 收 JSON-RPC；三个工具 `contractText` / `riskClauseHits` / `riskRuleCatalog`；新增工具只改工具类，装配处与主流程零改动 |
| b7 | 低置信转人工 + 快照续跑 + 幂等 | `contract.audit.confidence-threshold=0.90`：已出报告且 `confidence` 低于阈值 → `status=3` 待人工并存中间快照；人审接口 `list` / `approve` / `reject` 走 JWT 拦截器；`resume` 从快照续跑失败行，重试上限 `max-retry=2`；默认幂等键 `contract:<fileId>` + 唯一索引 `uk_idempotency` |
| b8 | 条款级评测集 | 12 份标注样本 + 11 条规则口径；`eval.mjs` 输出规则级准确率 / 耗时 / token 并落 `contract_eval_result`；实测 precision 0.9333 / recall 1.0 / F1 0.9655 / exactMatch 83.33% / 平均耗时 2329.3ms / 平均 token 550.8+419.4，详见 [b8-results.md](deploy/verify/eval/b8-results.md) |
| b9 | 容器化 + 前端四页 | 一个 `Dockerfile.app` 按 `ARG MODULE` 打 `web-admin` / `ai`；`Dockerfile.frontend` 构建 Vue 产物交给 Nginx；compose 六服务一键起，全部带 healthcheck；镜像层不含口令（`.dockerignore` 挡 `application-local.yml` 与 `.env`）；Postman 四步截图在 `docs/assets/` |

---

## 系统架构

```mermaid
flowchart LR
    FE["Vue 3 后台四页<br/>登录 / 房源列表 / 房源详情 / 合同审核"]
    NG["Nginx :8088<br/>静态资源 + 同源反代"]
    ADMIN["web-admin :8080<br/>登录链 / 房源聚合 / 租约 / 人审"]
    AI["ai :8081<br/>合同审核 / SSE / MCP Server"]
    LLM["OpenAI 兼容 LLM<br/>DeepSeek / 通义"]
    MySQL[("MySQL 8 :3306")]
    Redis[("Redis 7 :6379")]
    Silo[("Silo / MinIO :9000")]

    FE --> NG
    NG -- "/admin/**" --> ADMIN
    NG -- "/ai/**" --> AI
    ADMIN --> MySQL
    ADMIN --> Redis
    AI --> MySQL
    AI --> Silo
    AI --> LLM
```

```mermaid
flowchart TD
    A["POST /ai/contract/upload"] --> B["白名单 + ≤10MB 校验"]
    B --> C["私有桶 contract/ + contract_file 登记"]
    C --> D["正文抽取<br/>POI / PDFBox / 直读"]
    D --> E["ClauseRetriever 检索 11 条规则"]
    E --> F["装配 Prompt → ChatClient 流式调用"]
    F --> G["解析 JSON 风险点"]
    G --> H["计算置信度<br/>可回指原文占比"]
    H --> I{"confidence < 0.90 ?"}
    I -- "是" --> J["status=3 待人工<br/>保存中间快照"]
    I -- "否" --> K["status=1 已出报告"]
    F -. "上游失败" .-> L["status=2 失败留痕<br/>+ error_msg 串 cause 链"]
    J --> M["人工通过 4 / 驳回 5"]
    L --> N["POST review/{id}/resume<br/>从快照续跑，上限 2 次"]
```

**合同审核状态机（b7）**

| 状态 | 枚举 | 说明 |
|---|---|---|
| 1 | 已出报告 | 审核成功且 `confidence >= 阈值` |
| 2 | 失败留痕 | 未产出报告；`findings` / `confidence` / token 为 `NULL` |
| 3 | 待人工 | 已出报告但 `confidence < 0.90`（含 `confidence = 0`），存 `snapshot` |
| 4 | 人工通过 | `POST /admin/contract/review/{id}/approve` |
| 5 | 人工驳回 | `POST /admin/contract/review/{id}/reject` |

> 阈值只判 `confidence != null` 的已出报告：`NULL + status=2` 是失败，`NULL + status=1` 是无风险点，`0` 是出了但全部回指不上原文。

---

## 技术栈

| 层 | 选型 |
|---|---|
| 语言 / 构建 | Java 21、Maven 3.9、Spring Boot 3.4.1 |
| 持久层 | MyBatis-Plus 3.5.9（分页插件、条件构造、逻辑删除、`@TableLogic`） |
| 数据库 / 缓存 / 对象存储 | MySQL 8、Redis 7、Silo（`pgsty/silo:latest`，MinIO 兼容） |
| 认证 | jjwt 0.12.7 + Redis 会话键（JWT 可撤销）、EasyCaptcha |
| AI | Spring AI 1.0.0 GA、OpenAI 兼容端点（DeepSeek / 通义 compatible-mode）、MCP Server（webmvc） |
| 文档解析 | Apache POI 5.2.5（docx）、PDFBox 3.0.3（pdf） |
| 文档 / 测试 | Knife4j 4.5.0、JUnit 5 + Mockito |
| 前端 | Vue 3.5 + Vite 6 + vue-router 4（无重型 UI 库，四页手写） |
| 部署 | Docker / Docker Compose、Nginx（静态资源 + 同源反代 + SSE 关缓冲） |

---

## 快速开始

### 前置条件

- JDK 21、Maven 3.9（本地开发）或已安装 Docker 与 Compose（容器部署）
- 一个 OpenAI 兼容的大模型 API Key（DeepSeek 或通义 compatible-mode；无 Key 时可用 `deploy/verify/mock-llm.mjs` 假上游）
- 演示数据随 `deploy/init/rapartment.sql` 首次初始化自动导入

### 方式一：Docker Compose 一键起（推荐）

```bash
cd deploy
cp .env.example .env
# 编辑 .env，填：MYSQL_ROOT_PASSWORD / MINIO_ROOT_USER / MINIO_ROOT_PASSWORD /
#              JWT_SECRET / LLM_API_KEY（可选 LLM_BASE_URL / LLM_MODEL）
```

```bash
# 小内存机器（3.8G VM）不要一条 up --build 并发构建三镜像，按顺序逐镜像构建：
docker compose stop
docker compose build frontend
docker compose build web-admin
docker compose build ai
docker compose up -d
docker compose ps        # 等待 6 个容器全部 healthy
```

> 内存充足的机器可以直接 `docker compose up -d --build`；3.8G VM 上并发构建会把虚拟机打挂（实测踩坑见 [deploy/README.md](deploy/README.md) 第 7 条）。

| 服务 | 地址 | 说明 |
|---|---|---|
| 前端 | `http://<host>:8088` | 登录 / 房源列表 / 房源详情 / 合同审核 |
| 后台 API | `http://<host>:8080` | Knife4j 文档：`/doc.html` |
| AI 服务 | `http://<host>:8081` | `/ai/ping`、`/ai/contract/**`、`/sse` |
| MySQL / Redis / Silo | `3306` / `6379` / `9000`（控制台 `9001`） | 数据卷挂 `deploy/data/` |

演示账号：`admin / 123456`（初始化 SQL 中的 BCrypt 哈希）。配置来源、验收命令与环境坑见 [deploy/README.md](deploy/README.md)。

### 方式二：本地开发

1. 启动 MySQL / Redis / Silo（可用 VM 上的 `192.168.12.129` 或本机容器）。
2. 在两个被 `.gitignore` 忽略的文件中填本地连接与模型密钥：
   - `web-admin/src/main/resources/application-local.yml`：datasource、redis、jwt secret
   - `ai/src/main/resources/application-local.yml`：datasource、minio、`spring.ai.openai.api-key`
3. 打包并启动后端：

```bash
mvn -B clean package -DskipTests
java -jar web-admin/target/web-admin-1.0-SNAPSHOT.jar
java -jar ai/target/ai-1.0-SNAPSHOT.jar
```

4. 启动前端：

```bash
cd frontend/rapartment-admin
npm install
npm run dev            # http://localhost:5173
```

开发代理默认指向 `192.168.12.129:8080` / `:8081`，可用环境变量覆盖：

```bash
VITE_PROXY_ADMIN=http://127.0.0.1:8080 VITE_PROXY_AI=http://127.0.0.1:8081 npm run dev
```

> 本地直接 `mvn package` 的 fat jar 会带 `application-local.yml`，只能本机使用；容器镜像必须从源码 build。
> `pom.xml` 里保证 Mockito 可启动的 surefire `argLine` 配置不要删。

---

## 页面预览

Postman 四步（captcha → login → info → logout）由 `docs/postman/Rapartment-b2-login.postman_collection.json` 定义，经 Newman 生成 [HTML 报告](docs/assets/b2-postman-report.html)，四张步骤截图如下：

| ① 获取验证码 | ② 登录 | ③ 查询会话信息 | ④ 退出登录 |
|---|---|---|---|
| ![step1](docs/assets/b2-step1-captcha.png) | ![step2](docs/assets/b2-step2-login.png) | ![step3](docs/assets/b2-step3-info.png) | ![step4](docs/assets/b2-step4-logout.png) |

前端四页路由：

| 路由 | 页面 | 调用的链路 |
|---|---|---|
| `/login` | 登录 | `GET /admin/login/captcha` → `POST /admin/login`（BCrypt + Redis 验证码 + 写会话键） |
| `/rooms` | 房源列表 | `GET /admin/room/list`（房间 / 公寓 / 首图 3 次查询） |
| `/rooms/:id` | 房源详情 | `GET /admin/room/detail?id=`（b1 聚合 + 缓存；标签 / 配套 / 图集） |
| `/contracts` | 合同审核 | 列表 / 上传 / 历史报告，审核走 SSE `GET /ai/contract/{id}/review/stream`；低置信 `status=3` 时页面「通过 / 驳回」调 `/admin/contract/review/{id}/approve\|reject` |

合同审核页 SSE 事件约定：`stage`（阶段进度）、`delta`（模型增量文本）、`done`（落库后的报告行）、`error`（业务码，不透堆栈）。前端在收到 `done` / `error` 后主动 `close()`，避免 `EventSource` 自动重连又触发一次审核。

---

## 接口概览

### web-admin（:8080，走 JWT 拦截器；`/admin/login/**` 放行）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/admin/login/captcha` | 图形验证码（Redis 5min） |
| POST | `/admin/login` | 登录，写 `admin:token:<uid>` |
| POST | `/admin/login/logout` | 登出，先比对再删会话键 |
| GET | `/admin/info` | 当前登录用户（userId 来自 ThreadLocal） |
| GET | `/admin/room/list` | 房源摘要列表（前端卡片） |
| GET | `/admin/room/detail?id=` | 房源详情聚合 + 缓存 |
| POST | `/admin/room/release` | 上架 / 下架，写后删缓存 |
| POST | `/admin/agreement/save` / `status` / `scan-expired` | 租约保存 / 状态流转 / 批量扫到期 |
| GET | `/admin/contract/review/list?status=&limit=` | 人审列表 |
| POST | `/admin/contract/review/{id}/approve` / `reject` | 人工通过 / 驳回（`?comment=`） |
| — | `/admin/attr/**`、`/admin/label/**`、`/admin/fee/**`、`/admin/feeValue/**`、`/admin/payment/**`、`/admin/facility/**`、`/admin/term/**`、`/admin/region/**` | 基础数据与地区三级 |

### ai（:8081，目前无登录拦截器，见「已知限制」）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/ai/ping` | 探活 |
| POST | `/ai/contract/upload` | 上传合同（pdf/docx/md/txt ≤10MB） |
| GET | `/ai/contract/list` | 最近 20 份合同 |
| GET | `/ai/contract/{id}` / `{id}/text` | 合同登记 / 正文抽取 |
| POST | `/ai/contract/{id}/review?idempotencyKey=` | 同步审核（默认幂等键 `contract:<fileId>`） |
| GET | `/ai/contract/{id}/review/stream?idempotencyKey=` | SSE 流式审核 |
| GET | `/ai/contract/{id}/reviews` | 历史报告倒序 |
| POST | `/ai/contract/review/{id}/resume` | 失败行从快照续跑（上限 2 次） |
| POST | `/ai/eval/results` | 批量写入评测结果 |
| GET | `/ai/eval/summary?runId=` | 从库重算评测汇总 |
| GET | `/sse` + POST `/mcp/message` | MCP Server（initialize / tools/list / tools/call） |

### 业务码速查

| 号段 | 含义 |
|---|---|
| 200 / 201 / 202 / 204 / 206 | 成功 / 失败 / 参数不正确 / 数据异常 / 重复提交 |
| 302 / 303 / 304 | 验证码错误 / 过期 / 未输入 |
| 305 / 306 / 307 / 308 | 未登录 / 账号不存在 / 用户名或密码错误 / 账号禁用 |
| 601 / 602 | token 过期 / token 非法 |
| 701–707 | 未选择文件 / 类型不在白名单 / 超过大小 / 合同不存在 / 对象存储不可用 / 正文抽取失败 / 审核未产出报告 |
| 708–711 | 重试已达上限 / 审核状态冲突 / 快照缺失 / 报告不存在 |

---

## 验收与测试

### 编译与单测

```bash
mvn -o -q test -pl web-admin -am        # 离线；有网时去掉 -o；期望 Tests run: 2, Failures: 0
mvn -B clean package -DskipTests        # 产出 web-admin / ai 两个可执行 jar
cd frontend/rapartment-admin && npm run build
```

### 接口验收脚本

脚本都在 `deploy/verify/`，通过 `BASE`（以及 `BASE_AI` / `BASE_ADMIN` / `BASE_AI_FAIL`）切换本机 / VM / 容器。

| 脚本 | 覆盖 | 期望 | 备注 |
|---|---|---|---|
| `regression.mjs` | 验证码、BCrypt 登录、Redis 会话、枚举转换、XML 聚合、分页、缓存、登出 | 25 项全过 | 内部裸 TCP 连 Redis，默认 `192.168.12.129:6379`，可设 `REDIS_HOST` / `REDIS_PORT` |
| `ai-chain.mjs` | 上传、私有桶、抽取、审核、失败留痕 | 20 项全过 | `REVIEW_MODE=real` 走真上游 |
| `mcp-probe.mjs` | `/sse` 握手、initialize、tools/list、tools/call | 12 项全过 | tools 含 `contractText` / `riskClauseHits` / `riskRuleCatalog` |
| `sse-probe.mjs` | SSE 事件顺序、经 Nginx 不缓冲、mock 置信度扣减、失败 707 | 三路全过 | `REVIEW_MODE=real\|mocked\|fail` |
| `b7-review.mjs` | 低置信转人工、幂等、人审通过/驳回、709、失败续跑 707→708 | 21 项全过 | 需 mock 上游 8083 + 失败上游 8082 + web-admin 8080 |
| `eval.mjs` | 12 份样本评测 → `contract_eval_result` → summary | 退出码 0 | `RUN_ID=b8-20261215`；汇总与 `/ai/eval/summary` 一致 |
| `paiagent-mcp-probe.mjs` | paiAgent 侧 MCP 握手 + tools/list | 三项全过 | 针对 paiAgent 后端 8084（另一仓库） |

```bash
# 常用命令
BASE=http://127.0.0.1:8080 node deploy/verify/regression.mjs
BASE=http://127.0.0.1:8081 node deploy/verify/ai-chain.mjs
BASE=http://127.0.0.1:8081 node deploy/verify/mcp-probe.mjs
BASE=http://127.0.0.1:8081 REVIEW_MODE=real node deploy/verify/sse-probe.mjs
BASE=http://192.168.12.129:8088 REVIEW_MODE=real node deploy/verify/sse-probe.mjs   # 经 Nginx 验不缓冲

# b7（需三个实例：8083 mock / 8082 fail / 8080 web-admin）
BASE_AI=http://127.0.0.1:8083 BASE_ADMIN=http://127.0.0.1:8080 \
BASE_AI_FAIL=http://127.0.0.1:8082 node deploy/verify/b7-review.mjs

# b8
BASE=http://127.0.0.1:8081 RUN_ID=b8-20261215 node deploy/verify/eval.mjs
curl -s 'http://127.0.0.1:8081/ai/eval/summary?runId=b8-20261215'

# P4（paiAgent 仓库侧探针）
node deploy/verify/paiagent-mcp-probe.mjs
```

### SSE 假上游（脱网也能验）

```bash
node deploy/verify/mock-llm.mjs 9099
java -jar ai/target/ai-1.0-SNAPSHOT.jar --server.port=8083 \
  --spring.ai.openai.base-url=http://127.0.0.1:9099
java -jar ai/target/ai-1.0-SNAPSHOT.jar --server.port=8082 \
  --spring.ai.openai.base-url=http://127.0.0.1:9999
BASE=http://127.0.0.1:8083 REVIEW_MODE=mocked node deploy/verify/sse-probe.mjs
BASE=http://127.0.0.1:8082 REVIEW_MODE=fail   node deploy/verify/sse-probe.mjs
```

### Postman 集合

```bash
# 在 Postman 中导入 docs/postman/Rapartment-b2-login.postman_collection.json，配置 baseUrl 环境变量即可运行
# 或用 Newman（Postman CLI）无头运行并导出 htmlextra 报告：
npx newman run docs/postman/Rapartment-b2-login.postman_collection.json \
  -e <env.json> -r htmlextra --reporter-htmlextra-export docs/assets/b2-postman-report.html
```

### 验收记录表

| 项 | 结果 |
|---|---|
| 编译 + JUnit 2 用例 | 通过 |
| `regression.mjs` 25 项 | 通过 |
| `ai-chain.mjs` 20 项（真上游） | 通过 |
| `mcp-probe.mjs` 12 项 | 通过 |
| `sse-probe.mjs`（real / mocked / fail + 经 Nginx 8088） | 通过 |
| `b7-review.mjs` 21 项 + VM 前端待人工通过/驳回 UI | 通过 |
| `eval.mjs` 12 样本（`runId=b8-20261215`） | 通过 |
| 六容器 healthy + 重启数据不丢 | 通过 |
| 安全项：无口令入库 / 镜像、桶策略 `images/*` 200 & `contract/*` 403 | 通过 |

---

## 实测数据

> 以下均为 2026-12-15 在 VM `192.168.12.129`（4 vCPU / 3.8G）与本机实测值；只报相对量与可复现口径，不报绝对并发结论。

**b1 缓存相对量**（`room_info` 14 行，小数据集）

| 指标 | 结果 |
|---|---|
| 未命中回源（7 条 SQL）平均耗时 | 16.16ms |
| 命中（1 次 Redis GET）平均耗时 | 3.77ms（约 4.3×） |
| JMeter 20 线程 × 25 循环（热态） | 平均 5.04ms / P95 11ms / 吞吐 548.8 req/s |

**b5 / b7 / b8 AI 链**

| 项 | 结果 |
|---|---|
| SSE 真上游流式审核 | 约 2.3s，约 526 个 delta，token 777/526，confidence=1 |
| SSE mock 上游 | confidence=0.833（故意掺一条回指不上原文的 `extra`） |
| 上游不可达 | `error` 事件 707，库内仍落 `status=2` 一行 |
| b7 待人工 / 续跑 | `status=3` 存快照；失败行 `resume` 两次 707 后第三次 708；重复提交命中幂等键返回同一行 |
| b8 评测（`b8-20261215`，`deepseek-chat`） | TP=28 / FP=2 / FN=0；precision 0.9333、recall 1.0、F1 0.9655、exactMatch 0.8333（10/12）；平均耗时 2329.3ms；平均 token 550.8+419.4 |

**容器**

| 镜像 | 大小 |
|---|---|
| `rapartment/web-admin:local` | 556 MB |
| `rapartment/ai:local` | 590 MB |
| `rapartment/frontend:local` | 73.8 MB |

**口径说明**

- b1：`room_info` 仅 14 行，缓存收益只报相对倍数与行为验证，不报绝对 QPS 结论；耗时数字会随宿主内存/换页状态波动。
- b8：只有 12 份样本、标注由助手按规则库生成、需本人复核，数字仅在同环境同模型下比较，不作 benchmark 对外宣称。

---

## 关键设计决策

| 决策 | 理由 |
|---|---|
| AI 审核独立进程（8081） | 与后台解耦、独立扩容；也是「业务侧加工具不改主流程」的边界 |
| 置信度计算而非模型自报 | 只有 `ruleId` 在本次检索命中且 `clause` 能在正文原样回指才计入分子，模型自报分数不可信 |
| 失败也落一行（`status=2`） | 可追溯；`findings` / `confidence` / token 用 `NULL` 而非 `0`，区分「没出报告」与「出了但都不可信」 |
| 低置信转人工 + 中间快照 | 阈值只判 `confidence != null` 的已出报告；快照存正文/命中/模型原文/findings/confidence，续跑不重做抽取与检索 |
| 幂等键 + 唯一索引 | 默认 `contract:<contractFileId>`，先插占位行 + `DuplicateKeyException` 并发兜底，同一合同重复提交返回同一行 |
| 抽取结果不落库 | 纯函数可重算，减少存储与一致性负担 |
| MCP 走 webmvc 不走 stdio | 与 `/ai/**` 共用 8081 及同一 servlet 容器，不额外开端口，避免和日志挤 stdout |
| 工具类不带 `@Component` | 在 `McpToolConfiguration` 显式 `new`，才能证明「加工具没动装配」 |
| 合同桶私有、`images/*` 公开 | 只放开房源图匿名读；合同涉隐私，匿名 GET 返 403 |
| SSE 前端 `done` 后主动 `close()` | 否则 `EventSource` 自动重连会再触发一次审核；Nginx `/ai/` 段必须 `proxy_buffering off` |
| 租约到期条件更新 | `UPDATE ... WHERE status=2 AND lease_end_date < CURDATE()` 天然幂等，多实例重复执行第二次影响 0 行 |
| 镜像从源码 build | 本机 fat jar 含 `application-local.yml`；`.dockerignore` 挡口令文件，容器只走环境变量注入 |

---

## 项目结构

```
Rapartment/
├── core/                         原 common + model 合并：实体、枚举、Result、异常、JWT、RedisConstant、共享 Mapper
├── web-admin/                    后台管理端（:8080）：登录链、房源聚合与缓存、租约状态机、人审、基础管理接口
├── ai/                           AI 合同审核独立进程（:8081）：上传 → 抽取 → 检索 → 审核 / SSE / MCP / 评测
│   └── src/main/resources/
│       ├── application.yml
│       └── clause-rules.yml      11 条合同风险规则（加规则不改代码）
├── frontend/rapartment-admin/    Vue 3 后台四页：登录 / 房源列表 / 房源详情 / 合同审核
├── deploy/
│   ├── docker-compose.yml        mysql / redis / minio / web-admin / ai / frontend 六服务
│   ├── Dockerfile.app            ARG MODULE 打 web-admin 或 ai
│   ├── Dockerfile.frontend       node:20-alpine 构建 → nginx:1.27-alpine
│   ├── nginx.conf                SPA fallback + /admin、/ai 反代（SSE 关缓冲）
│   ├── init/rapartment.sql       建表 + 种子数据（含 42 条房源图、BCrypt 管理员）
│   ├── verify/                   验收脚本（regression / ai-chain / mcp-probe / sse-probe / b7-review / eval）
│   ├── verify/eval/              b8 12 份样本、标注 annotations.json、b8-results.md
│   └── jmeter/                   b1 压测计划与结果
├── docs/
│   ├── assets/                   Postman 四步截图 + Newman HTML 报告
│   └── postman/                  登录四步 Postman Collection
├── README.md
└── pom.xml                       三模块聚合 + 依赖版本管理
```

---

## 已知限制

1. **对象存储镜像不是官方 MinIO**：沿用 `pgsty/silo:latest`，对外语义按 MinIO/S3 兼容接口使用。
2. **房源图片不是实拍**：42 条 `graph_info.url` 已迁到自家桶 `rapartment/images/`，但图源是课程资料包里的 10 张示意图；桶策略只放开 `images/*` 匿名读，`contract/*` 保持私有。
3. **数据量很小**：`room_info` 仅 14 行；b8 仅 12 份样本且标注待复核。所有数字只作可复现的相对量。
4. **`application-local.yml` 不能进镜像**：容器镜像必须从源码 build，口令只通过环境变量注入。
5. **SSE 依赖 Nginx 关缓冲**：`deploy/nginx.conf` 的 `/ai/` 段设置了 `proxy_buffering off`；自建反代漏掉会退化成「结束后一次性出字」。
6. **`/ai/**` 目前没有鉴权拦截器**：上传、审核、SSE、评测写入均依赖内网/演示环境隔离，对外暴露前需补鉴权或网关限制。
7. **b7 人审只有通过/驳回**：驳回后不自动重跑；失败行续跑上限 2 次，超过返回 708。
8. **b9③ 截图由 Newman 报告渲染**：Postman 桌面端在无头会话启动即退，集合本身可直接导入 Postman 手动运行。
9. **内存敏感**：3.8G VM 上不要并发构建三个镜像，且 Spring 启动比开发机慢一个量级；报耗时需同时说明机器状态。

---

## Roadmap

- **C 端移动端**（当前不在交付范围）：移动端登录 / 找房 / 个人中心；`view_appointment`、`browsing_history` 表已在库里但代码为 0 行。
- 数据放大后的绝对 QPS 压测（需先把 `room_info` 灌到十万级）。
- `ClauseRetriever` 同义改写漏检评估与可选 embedding 召回。
- `/ai/**` 鉴权与限流。
- 综合 Code Review 与全量重构。

---

## 文档与素材

- 部署、配置来源与环境坑：[deploy/README.md](deploy/README.md)
- b1 缓存实测与测量陷阱：[deploy/jmeter/b1-results.md](deploy/jmeter/b1-results.md)
- b8 评测结果与口径：[deploy/verify/eval/b8-results.md](deploy/verify/eval/b8-results.md)
- Postman 集合：[docs/postman/Rapartment-b2-login.postman_collection.json](docs/postman/Rapartment-b2-login.postman_collection.json)
- Postman 四步截图与 Newman 报告：`docs/assets/`

---

## License

本项目为个人学习与作品展示项目，仓库未附开源许可证（默认保留所有权利）。引用或参考请注明出处。
