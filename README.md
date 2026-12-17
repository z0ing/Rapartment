# Rapartment（丛寓）

长租公寓租赁平台，包含**后台管理端**（公寓 / 房间 / 预约 / 租约 / 用户 / 系统管理）和**移动端**（找房、看房预约、我的租约）。

项目按 `com.rapartment` 包名从零实现，覆盖 Spring Boot 多模块工程、MyBatis-Plus 多表分页、JWT + Redis 双端鉴权、Redis 缓存三件套、短信登录与 Vue3 前后端联调。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | JDK 21 · Spring Boot 3.4.1 · MyBatis-Plus 3.5.9 · JJWT 0.12.7 · EasyCaptcha 1.6.2 · Knife4j 4.5.0（springdoc 2.8.6） |
| 存储 | MySQL 8 · Redis 7 · MinIO（对象存储，图片） |
| 前端 | Vite 6 · Vue 3 · Vue Router 4（不依赖 UI 组件库） |
| 部署 | Docker Compose（mysql / redis / minio）· JMeter（缓存压测） |

## 模块结构

```
Rapartment
├── common                 公共模块：Result / ResultCodeEnum / LeaseException / 全局异常 / JwtUtil / LoginUserHolder / RedisConstant
├── model                  实体与枚举：RoomInfo、ApartmentInfo、LeaseAgreement、ViewAppointment…（MyBatis-Plus 注解 + 枚举映射）
├── web
│   ├── web-admin          后台管理端服务（端口 8080）
│   └── web-app            移动端服务（端口 8081）
├── frontend
│   ├── rapartment-admin   后台管理前端（Vite 代理 /admin → 8080）
│   └── rapartment-h5      移动端 H5 前端（Vite 代理 /app → 8081）
├── deploy
│   ├── docker-compose.yml 基础设施编排（MySQL / Redis / MinIO）
│   ├── .env.example       密钥模板（复制为 .env 使用）
│   ├── init/rapartment.sql 初始化库表与种子数据
│   └── jmeter/            房源详情缓存压测计划与报告
└── pom.xml                父 POM，统一依赖版本
```

## 功能概览

### 后台管理端（`web-admin`，`/admin/**`）

- 登录：图形验证码 + JWT，token 存 Redis（删键即失效）
- 属性管理：支付方式、杂费（费用项 / 费用值）、租期、标签、配套、属性（属性名 / 属性值）、地区（省 / 市 / 区）
- 公寓管理：分页、保存 / 编辑、详情聚合（图片、标签、杂费、属性）、删除
- 房间管理：分页（多条件 + 租金排序）、保存 / 编辑、详情聚合
- 房源详情缓存：`app:room:<id>` Cache-Aside，随机 TTL 防雪崩 + 空值缓存防穿透
- 预约管理：分页、状态流转（待看房 → 已看房 / 已取消）
- 租约管理：分页、签约 / 编辑、状态机流转（待确认 → 已签约 → 退租中 → 已退租），定时扫描到期租约
- 文件上传：MinIO 存储，返回可访问图片 URL
- 用户管理、后台用户管理、岗位管理

### 移动端（`web-app`，`/app/**`）

- 登录：短信验证码（开发环境 mock，验证码写日志）+ 首次登录自动注册 + 退出登录
- 找房：省市区三级联动、支付方式筛选、租金区间与排序、房间分页
- 房间详情：公寓信息（标签 / 图片 / 最低租金）、房间图片、属性、配套、杂费、支付方式、可租租期
- 浏览历史：Redis ZSet 按用户存储，重复浏览只刷新时间，上限 20 条
- 看房预约：新增 / 编辑 / 取消 / 列表（仅本人可操作）
- 我的租约：按登录手机号查询列表，详情校验归属

## 快速开始

### 1. 准备环境

- JDK 21、Maven 3.9+
- Node.js 18+（前端构建）
- Docker（起 MySQL / Redis / MinIO）

### 2. 启动基础设施

```bash
cd deploy
cp .env.example .env        # 填写 MySQL / MinIO 口令
docker compose up -d
```

首次启动时 `deploy/init/rapartment.sql` 会自动导入 `rapartment` 库。

### 3. 配置后端本地密钥

以下文件已被 `.gitignore` 忽略，需按环境自行创建：

- `web/web-admin/src/main/resources/application-local.yml`
- `web/web-app/src/main/resources/application-local.yml`

必填项与示例见仓库提交历史或 `deploy/.env.example` 注释：

- `spring.datasource.*`：数据库连接（库名 `rapartment`）
- `jwt.secret`：JWT 签名密钥（两端各自配置）
- `minio.*`：MinIO 连接信息与 bucket（`rapartment`）
- 短信 provider：`app.sms.provider=mock` 时不需阿里云密钥

管理员初始账号与口令以 `deploy/init/rapartment.sql` 的种子数据为准。

### 4. 启动服务

```bash
# 后端（根目录）
mvn -pl web/web-admin -am clean package -DskipTests
java -jar web/web-admin/target/web-admin-1.0-SNAPSHOT.jar      # 8080
java -jar web/web-app/target/web-app-1.0-SNAPSHOT.jar          # 8081
```

```bash
# 后台管理前端（端口 5173）
cd frontend/rapartment-admin && npm install && npm run dev

# 移动端 H5（端口 5174）
cd frontend/rapartment-h5 && npm install && npm run dev
```

### 5. 接口文档

- 后台管理端：`http://localhost:8080/doc.html`
- 移动端：`http://localhost:8081/doc.html`

两端接口均通过 `access-token` 请求头携带 token，`/admin/login/**` 与 `/app/login/**` 免鉴权。

## 配置与安全约定

- 被 git 跟踪的文件不出现任何真实口令，只出现变量名或「见某文件」的指向
- `deploy/.env`、`**/application-local.yml`、`**/application-prod.yml` 不入库
- `deploy/docker-compose.yml` 中密钥用 `${VAR}` 插值，库名 / 容器名 / 端口 / bucket 明文可校验
- 登录态以 Redis 为准：JWT 验签 + Redis 会话比对，登出删除会话即失效
