# 构建参数默认使用国内镜像源，便于在受限网络下拉取基础镜像；
# 海外环境可通过 --build-arg MAVEN_IMAGE=maven:3.9-eclipse-temurin-17 覆盖。
ARG MAVEN_IMAGE=docker.m.daocloud.io/library/maven:3.9-eclipse-temurin-17
ARG JRE_IMAGE=docker.m.daocloud.io/library/eclipse-temurin:17-jre

FROM ${MAVEN_IMAGE} AS build
WORKDIR /workspace
COPY pom.xml .
COPY config/checkstyle config/checkstyle
COPY src src
RUN mvn -B -ntp -DskipTests package

FROM ${JRE_IMAGE}
WORKDIR /app
RUN groupadd --system --gid 10001 sparklink \
    && useradd --uid 10001 --gid sparklink --no-create-home --shell /usr/sbin/nologin sparklink
COPY --from=build /workspace/target/sparklink.jar /app/sparklink.jar
USER 10001:10001
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Dfile.encoding=UTF-8"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/sparklink.jar"]
