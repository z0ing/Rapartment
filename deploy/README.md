# 部署（b9⑥⑦ + 前端第六格）

六条服务：`mysql` / `redis` / `minio` / `web-admin` / `ai` / `frontend`。前端那格由 `Dockerfile.frontend` 构建 Vue 四页，Nginx 托管静态资源并同源反代 `/admin/`、`/ai/`。

## 一键起

```bash
git clone https://github.com/z0ing/Rapartment.git && cd Rapartment/deploy
cp .env.example .env      # 填 MYSQL_ROOT_PASSWORD / MINIO_* / JWT_SECRET / LLM_API_KEY
docker compose up -d --build
```

`--build` 只在首次或源码变更后需要。前端入口：`http://<宿主机>:8088`（演示账号 `admin / 123456`）。实测（VM 4 vCPU / 3.8 G / 18 G 根盘）：

| 动作 | 结果 |
|---|---|
| 首次 build 两个应用镜像 | `rapartment/web-admin:local` 556 MB、`rapartment/ai:local` 590 MB |
| 前端镜像 | `rapartment/frontend:local` 73.8 MB（`node:20-alpine` 构建 → `nginx:1.27-alpine` 托管，端口 `8088:80`） |
| `docker compose up -d`（空栈起全五服务） | 83 秒到「全部 Started」，两个 Java 容器再约 2 分钟转 healthy（前端第六格加入前实测） |
| `docker compose up -d`（镜像已构建、数据容器在跑） | 34 秒全部 Started，前端约 20 秒后转 healthy，六容器 `healthy` |
| 拉基础镜像 | `maven:3.9-eclipse-temurin-21` 814 MB、`eclipse-temurin:21-jre` 462 MB |

## 容器里的配置从哪来

`application-local.yml` 被 `.dockerignore` 挡在构建上下文之外，**镜像层里没有任何口令**——已从 `rapartment/ai:local` 里把 jar 掏出来验过：`BOOT-INF/classes/` 下只有 `application.yml` 与 `clause-rules.yml`。

因此容器一律靠环境变量注入，Spring 的环境变量优先级高于 yml，所以容器内不需要 local profile 文件：

| 变量 | 消费者 | 说明 |
|---|---|---|
| `SPRING_DATASOURCE_URL/USERNAME/PASSWORD` | 两个应用 | 主机名写服务名 `mysql`，不是宿主机 IP |
| `SPRING_DATA_REDIS_HOST` | web-admin | 同上，指 `redis` |
| `JWT_SECRET` | web-admin | **必须与开发机那份同值**，否则同一个库里签出的 token 在容器里验不过 |
| `MINIO_ENDPOINT/ACCESS_KEY/SECRET_KEY` | ai | 指 `http://minio:9000` |
| `SPRING_AI_OPENAI_API_KEY/BASE_URL/CHAT_OPTIONS_MODEL` | ai | 大模型端点 |

JVM 堆不写死 `-Xmx`，用 `-XX:MaxRAMPercentage=55` 跟随容器限额（`JAVA_TOOL_OPTIONS`）。

## 验收

现成的三个脚本都吃 `BASE` 环境变量，指向哪套就跑哪套，不需要为容器化另写脚本：

```bash
BASE=http://<宿主机>:8080 node deploy/verify/regression.mjs   # 后台 25 项
BASE=http://<宿主机>:8081 node deploy/verify/ai-chain.mjs      # b5 链 20 项
BASE=http://<宿主机>:8081 node deploy/verify/mcp-probe.mjs     # b6 MCP 12 项
```

## 环境上的坑（都实测过）

1. **VM 直连 Docker Hub 与 GitHub 都不通**，`daemon.json` 里三个 mirror 只有 `docker.m.daocloud.io` 活着（另两个分别 403 与不可达），而 `docker pull` 会被那条 403 的顶死。所以 [Dockerfile.app](file:///G:/code/Rapartment/deploy/Dockerfile.app) 用 `ARG BASE=docker.m.daocloud.io/library` 写全路径——**不改宿主机的 Docker 守护配置**，换环境时覆盖这个 ARG 即可。
2. Maven 走 [deploy/maven-settings.xml](file:///G:/code/Rapartment/deploy/maven-settings.xml) 里的公共镜像（文件内无任何凭据，才敢进库）。
3. 磁盘：虚拟盘从 10 G 扩到 20 G 之后，还要 `lvextend -l +100%FREE` + `resize2fs` 才真正可用；只扩盘不扩卷，`df` 还是原来那么大。
4. 从宿主机外用 Node 打容器端口时，**别复用 keep-alive 连接**（`agent: false`）：经 docker-proxy 的空闲连接会被静默关闭，导致随机的 `ECONNRESET`——[ai-chain.mjs](file:///G:/code/Rapartment/deploy/verify/ai-chain.mjs) 里注释了这件事。
5. `/admin/ping` 在容器和开发机上一样返 305：拦截器只放行 `/admin/login/**`。要探活用 `/admin/login/captcha`，别拿 ping 当匿名健康端点。
6. VM 只有 3.8 G 内存，两个 JVM + MySQL 挤在一起，Spring 启动比开发机慢一个量级（root context 63.8 秒 vs 本机 6 秒）。**报耗时数字时必须连机器状态一起报。**
7. **小内存机上不要 `docker compose up -d --build` 三镜像并发构建**：3.8 G VM 上会直接把系统打挂（实测 SSH/ICMP 全超时，需强制 reset）。先 `docker compose stop`，再逐镜像 `docker compose build frontend` / `web-admin` / `ai`，最后 `docker compose up -d`。
