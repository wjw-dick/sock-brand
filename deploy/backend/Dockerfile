# 多阶段构建：Maven 编译 → JRE 运行
# 构建上下文为项目根目录：docker compose -f deploy/docker-compose.yml build backend

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 先复制 pom 以复用依赖缓存
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY backend/src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:17-jre

ENV TZ=Asia/Shanghai \
    LANG=C.UTF-8 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=Asia/Shanghai"

RUN groupadd --system app && useradd --system --gid app --home /app app \
    && mkdir -p /app /data/storage \
    && chown -R app:app /app /data

WORKDIR /app
COPY --from=build /build/target/sock-brand-backend.jar /app/app.jar
RUN chown app:app /app/app.jar

USER app
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
