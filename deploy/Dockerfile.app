# ============================================================
# 后端与 ai 共用的多阶段镜像（ARG MODULE 决定 build 哪个模块）
# ============================================================
# 为什么在 VM 上从源码 build 而不是本机打 jar 传上去：
#   application-local.yml 被 gitignore，仓库里没有它——镜像里因此天然不含任何口令，
#   容器全靠环境变量拿配置（见 docker-compose.yml 的 environment 段）。
#   本机那个 70MB 的 fat jar 是把 local yml 一起烤进去的，拿它做镜像等于把口令写进镜像层。
#
# 依赖层单独 cache：先只 COPY 各 pom.xml 跑 dependency:go-offline，
# 之后改源码重打镜像不会重新下载全量依赖。

# VM 到 Docker Hub 直连不通、且 daemon.json 里三个 mirror 只有 daocloud 活着
# （实测：docker pull alpine 被那条 403 的 aliyun mirror 顶死，写全路径就能拉）。
# 不改 VM 的守护配置，所以把 registry 提到 ARG 里换环境。
ARG BASE=docker.m.daocloud.io/library
FROM ${BASE}/maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src

# 国内网络直连 Maven Central 很慢，换公共镜像（文件里只有镜像地址，不含任何凭据）
COPY deploy/maven-settings.xml /root/.m2/settings.xml

ARG MODULE
COPY pom.xml ./
COPY core/pom.xml core/
COPY web-admin/pom.xml web-admin/
COPY ai/pom.xml ai/
# go-offline 只是把依赖灌进缓存层；它偶尔因插件元数据报非零退出，这里容忍，
# 真正的下载保证在下一层 package 时发生
RUN mvn -B -q -pl "$MODULE" -am dependency:go-offline || true

COPY core/src core/src
COPY web-admin/src web-admin/src
COPY ai/src ai/src

RUN test -n "$MODULE" || (echo "必须传 --build-arg MODULE=web-admin|ai" && false) \
    && mvn -B -q -pl "$MODULE" -am -DskipTests package

FROM ${BASE}/eclipse-temurin:21-jre
WORKDIR /app
ARG MODULE
COPY --from=build /src/${MODULE}/target/${MODULE}-1.0-SNAPSHOT.jar app.jar
# 容器里让 JVM 按 cgroup 限额取堆，别写死 -Xmx（VM 内存本来就不宽裕）
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=55 -Dfile.encoding=UTF-8"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
