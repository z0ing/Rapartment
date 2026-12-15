# Rapartment（丛寓）

长租公寓租赁平台的后台管理端 + AI 合同审核独立进程。项目以「可复现的工程链路」为目标：每条后端能力都从接口入口验到落库/回源，配套可重跑的验收脚本与相对性能数据。

> 当前交付范围是 **B 端后台 + AI 合同审核链**（`web-admin` / `ai` / `frontend` 四页）。C 端移动端不在本次交付内，放在下方 Roadmap。

## 技术栈

| 层 | 选型 |
|---|---|
| 语言 / 构建 | Java 21、Maven 3.9、Spring Boot 3.4.1 |
| 持久层 | MyBatis-Plus 3.5.9（分页插件、条件构造、逻辑删除、`@TableLogic`） |
| 数据库 / 缓存 / 对象存储 | MySQL 8、Redis 7、Silo（`pgsty/silo:latest`，MinIO 兼容） |
| 认证 | jjwt 0.12.7 + Redis 会话键（JWT 可撤销） |
| AI | Spring AI 1.0.0 GA、OpenAI 兼容端点（DeepSeek / 通义 compatible-mode）、MCP Server（webmvc） |
| 文档 / 测试 | Knife4j 4.5.0、JUnit 5 + Mockito |
| 前端 | Vue 3 + Vite 6 + vue-router（无重型 UI 库，四页手写） |
| 部署 | Docker / Docker Compose、Nginx（静态资源 + 同源反代） |

## 模块结构

```
core/                         原 common + model 合并：实体、枚举、Result、异常、JWT、RedisConstant、共享 Mapper
web-admin/                    后台管理端（8080）：登录链、房源聚合与缓存、租约状态机、基础管理接口
ai/                           AI 合同审核独立进程（8081）：上传 → 正文抽取 → 条款检索 → 审核落库 / SSE 流式输出 / MCP 工具
frontend/rapartment-admin/    Vue3 后台四页：登录 / 房源列表 / 房源详情 / 合同审核
deploy/                       docker-compose、Dockerfile.app、Dockerfile.frontend、nginx.conf、初始化 SQL、验收脚本与 JMeter 计划
```

```
Browser (Vue3)
    │  http://<host>:8088
    ▼
Nginx  ──/admin/──▶  web-admin :8080 ──▶ MySQL / Redis
       ──/ai/─────▶  ai :8081        ──▶ MySQL / Silo / LLM API
```

## 功能与对应简历点

| 编号 | 能力 | 关键实现 |
|---|---|---|
| b1 | 房源详情聚合 + 缓存三件套 | `GET /admin/room/detail` 分 6 次查询、Java 装配 VO；空值缓存防穿透（`__NULL__`，60s）、基础 TTL 30min + 0~9min 随机抖动防雪崩、上下架更新后删缓存。相对量结果见 [b1-results.md](deploy/jmeter/b1-results.md) |
| b2 | JWT + Redis 登录链 | 图形验证码存 Redis 5min；口令 MD5 → BCrypt；签发 1 年 JWT，但登录态以 `admin:token:<uid>`（24h）为准，登出先比对再删，旧 token 立即 305；JUnit 两用例 |
| b3 | 租约状态机 + 定时任务幂等 | 7 态枚举 + `@Transactional` 先校验再入库；`@Scheduled` 条件更新扫到期，重复执行第二次影响 0 行 |
| b4 | 枚举转换 + 两表聚合 | 自定义 `ConverterFactory` 接住 `?type=1` 这类数字码；MyBatis `resultMap` + `<collection>` 做属性两表聚合（`/admin/attr/list`） |
| b5 | AI 合同审核链 | 上传白名单 `pdf/docx/md/txt` ≤10MB，对象进私有桶 `contract/` + `contract_file` 登记；抽取按后缀走 POI / PDFBox / 直读；`clause-rules.yml` 11 条风险规则 + `ClauseRetriever`；模型输出 JSON 解析为风险点，**置信度按「ruleId 命中且原文可回指」计算**而非模型自报；成败均写 `contract_review`，失败原因串整条 cause 链。b5⑧ 提供 `GET /ai/contract/{id}/review/stream` SSE（stage / delta / done / error） |
| b6 | MCP 工具化 | `spring-ai-starter-mcp-server-webmvc` 与 `/ai/**` 共用 8081：`GET /sse` 建流、`POST /mcp/message` 收 JSON-RPC；两个工具 `contractText` / `riskClauseHits`；新增第三个工具只动工具类，注册处与主流程零改动 |
| b7 | 低置信转人工 + 快照续跑 | `contract.audit.confidence-threshold=0.90`：已出报告且 `confidence` 低于阈值 → `status=3` 待人工并存中间快照；`/admin/contract/review/list`、`approve`/`reject` 人审接口走 JWT 拦截器；`/ai/contract/review/{id}/resume` 从快照续跑失败行，重试上限 `max-retry=2`，默认幂等键 `contract:<fileId>` 同一合同重复提交不产生第二份报告 |
| b8 | 条款级评测集 | 12 份标注样本 + 11 条规则口径；`eval.mjs` 输出规则级准确率 / 耗时 / token 并落 `contract_eval_result`；实测 precision 0.9333 / recall 1.0 / F1 0.9655 / 平均耗时 2329.3ms / 平均 token 550.8+419.4，详见 [b8-results.md](deploy/verify/eval/b8-results.md) |
| b9 | 容器化 + 前端四页 | 一个 `Dockerfile.app` 按 `ARG MODULE` 打 `web-admin` / `ai`；`Dockerfile.frontend` 构建 Vue 产物并交给 Nginx 反代；compose 六服务一键起，全部带 healthcheck；镜像层不含口令（`.dockerignore` 挡 `application-local.yml` 与 `.env`）；b9③ 四步截图在 `docs/assets/` |

**b1 实测口径（小数据集，只报相对量）**：`room_info` 14 行。同请求配对 60 组：未命中回源 7 条 SQL 平均 16.16ms，命中 1 次 Redis GET 平均 3.77ms（约 4.3×）；JMeter 20 线程 × 25 循环，热态平均 5.04ms、P95 11ms、吞吐 548.8 req/s。不报绝对 QPS 结论。

**b5 失败留痕**：未产出报告时接口返 707，但 `contract_review` 仍落一行 `status=2`；`findings` / `confidence` / token 为 `NULL` 而不是 `0`，供后续阈值判定区分「没出报告」与「出了但都不可信」。

**b7/b8 口径**：阈值只判定 `confidence != null` 的已出报告（NULL 且 `status=2` 是失败，NULL 且 `status=1` 是无风险点，`0` 是出了但全不可信）；b8 只有 12 份样本、标注需本人复核，数字仅在同环境同模型下比较。

## 快速开始

### 方式一：Docker Compose 一键起（推荐）

前置：VM/宿主机已装 Docker 与 Compose，且能访问 MySQL 初始化脚本所需的网络（首次启动自动导入 `deploy/init/rapartment.sql`）。

```bash
cd deploy
cp .env.example .env     # 填 MYSQL_ROOT_PASSWORD / MINIO_* / JWT_SECRET / LLM_API_KEY
# 小内存机器（3.8G VM）不要一次 up --build 并发构建三镜像，逐镜像构建：
docker compose stop
docker compose build frontend
docker compose build web-admin
docker compose build ai
docker compose up -d
docker compose ps        # 等待 6 个容器全部 healthy
```

> 内存充足的机器可以直接 `docker compose up -d --build`；3.8G VM 上并发构建会把虚拟机打挂（实测踩坑见 `deploy/README.md` 第 7 条）。

| 服务 | 地址 | 说明 |
|---|---|---|
| 前端 | `http://<host>:8088` | 登录 / 房源列表 / 房源详情 / 合同审核 |
| 后台 API | `http://<host>:8080` | Knife4j 文档：`/doc.html` |
| AI 服务 | `http://<host>:8081` | `/ai/ping`、`/ai/contract/**`、`/sse` |
| MySQL / Redis / Silo | `3306` / `6379` / `9000`（控制台 `9001`） | 数据卷挂 `deploy/data/` |

配置说明、验收命令与环境坑见 [deploy/README.md](deploy/README.md)。演示账号：`admin / 123456`（初始化 SQL 中的 BCrypt 哈希）。

### 方式二：本地开发

1. 启动 MySQL / Redis / Silo（可用 VM 上的 `192.168.12.129` 或本机容器）。
2. 在 `web-admin/src/main/resources/application-local.yml` 与 `ai/src/main/resources/application-local.yml` 填本地连接与模型密钥（该文件被 `.gitignore` 忽略，不入库）。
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

开发代理默认指向 `192.168.12.129:8080` / `:8081`，可用 `VITE_PROXY_ADMIN` / `VITE_PROXY_AI` 覆盖：

```bash
VITE_PROXY_ADMIN=http://127.0.0.1:8080 VITE_PROXY_AI=http://127.0.0.1:8081 npm run dev
```

## 前端四页

| 路由 | 页面 | 调用的链路 |
|---|---|---|
| `/login` | 登录 | `GET /admin/login/captcha` → `POST /admin/login`（BCrypt + Redis 验证码 + 写会话键） |
| `/rooms` | 房源列表 | `GET /admin/room/list`（批量摘要，房间/公寓/首图 3 次查询） |
| `/rooms/:id` | 房源详情 | `GET /admin/room/detail?id=`（b1 聚合 + 缓存；标签/配套/图集） |
| `/contracts` | 合同审核 | `GET /ai/contract/list`、`POST /ai/contract/upload`、`GET /ai/contract/{id}/reviews`，审核走 **SSE** `GET /ai/contract/{id}/review/stream`；低置信 `status=3` 时可在页面「通过 / 驳回」，调用 `/admin/contract/review/{id}/approve|reject` |

合同审核页的 SSE 事件约定：`stage`（阶段进度）、`delta`（模型增量文本）、`done`（落库后的报告行）、`error`（业务码，不透堆栈）。前端在收到 `done` / `error` 后主动 `close()`，避免 `EventSource` 在流结束后自动重连又触发一次审核。

## 验收脚本与参考产物

```bash
# 后台登录链 + 只读接口 + 文档分组（25 项）
BASE=http://127.0.0.1:8080 node deploy/verify/regression.mjs
# 合同上传 / 抽取 / 审核 / 失败留痕（20 项）
BASE=http://127.0.0.1:8081 node deploy/verify/ai-chain.mjs
# MCP 握手与 tools/list、tools/call（12 项）
BASE=http://127.0.0.1:8081 node deploy/verify/mcp-probe.mjs
# b5⑧ SSE 流式审核三路（真上游 / mock / 失败）
BASE=http://127.0.0.1:8081 REVIEW_MODE=real node deploy/verify/sse-probe.mjs
# b7 低置信转人工 + 人审通过/驳回 + 幂等 + 快照续跑重试上限
BASE_AI=http://127.0.0.1:8083 BASE_ADMIN=http://127.0.0.1:8080 \
BASE_AI_FAIL=http://127.0.0.1:8082 node deploy/verify/b7-review.mjs
# b8 12 份样本真实评测并落 contract_eval_result
BASE=http://127.0.0.1:8081 RUN_ID=b8-20261215 node deploy/verify/eval.mjs
# P4：paiAgent 侧 MCP 握手 + tools/list
node deploy/verify/paiagent-mcp-probe.mjs
```

- b1 缓存实测数据与测量陷阱：[deploy/jmeter/b1-results.md](deploy/jmeter/b1-results.md)
- b8 评测结果与口径：[deploy/verify/eval/b8-results.md](deploy/verify/eval/b8-results.md)
- b9③ Postman 四步集合与截图：`docs/postman/Rapartment-b2-login.postman_collection.json`、`docs/assets/b2-step1~4-*.png`
- 验收与熟悉教程：[docs/项目验收与熟悉教程.md](docs/项目验收与熟悉教程.md)
- 部署与环境坑：[deploy/README.md](deploy/README.md)

## 已知限制

1. **对象存储镜像不是官方 MinIO**：沿用 `pgsty/silo:latest`；对外语义按 MinIO/S3 兼容接口使用。面试被追问实现细节时要说明这是兼容实现而非官方镜像。
2. **房源图片不是实拍**：42 条 `graph_info.url` 已从课程服务器的死链迁到自家桶 `rapartment/images/`，但图源是课程资料包里的 10 张示意图。桶策略只放开 `images/*` 匿名读，`contract/*` 保持私有（匿名 GET 返 403）。
3. **数据量很小**：`room_info` 仅 14 行，缓存收益只报相对倍数与行为验证，不报绝对 QPS 结论；耗时数字会随宿主内存/换页状态波动。
4. **`application-local.yml` 不能进镜像**：本机直接 `mvn package` 会把 local 配置打进 fat jar，这类 jar 只可用于本机；容器镜像必须从源码 build（`.dockerignore` 已挡掉口令文件）。
5. **SSE 依赖 Nginx 关缓冲**：`deploy/nginx.conf` 的 `/ai/` 段设置了 `proxy_buffering off`，开发期 Vite 代理也不缓冲；自建反代时漏掉这一项会退化成「结束后一次性出字」。
6. **b8 样本与标注口径**：12 份合同样本与标注由助手按规则库生成，需本人复核后才对外复述数字；当前样本主要覆盖词面/正则典型写法，同义改写漏检留给后续 embedding 评估。
7. **`/ai/**` 目前没有鉴权拦截器**：上传、同步审核、SSE 流式审核、评测结果写入均靠部署环境限制在内网/演示范围；对外暴露前需补鉴权或网关限制。

## Roadmap

- **C 端移动端**（当前不在交付范围）：移动端登录 / 找房 / 个人中心；看房预约与浏览历史表已在库里但代码为 0 行。
- 数据放大后的绝对 QPS 压测（需先将 `room_info` 灌到十万级）。
- ClauseRetriever 同义改写漏检评估与可选 embedding 召回。
- 综合 Code Review 与全量重构。
