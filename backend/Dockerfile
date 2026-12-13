# 仅用于本地开发：提供 JDK 21 与 Maven Wrapper 同版本的 Maven。
# Windows 检出的 mvnw 是 CRLF，在 Linux 容器里会报 /bin/sh^M，所以镜像内预装 Maven 直接绕过它。
# 生产仍用仓库自带的 mvnw 打包，不依赖这个镜像。
FROM eclipse-temurin:21-jdk

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip ca-certificates

# 版本与 .mvn/wrapper/maven-wrapper.properties 的 distributionUrl 保持一致。
ARG MAVEN_VERSION=3.9.16
RUN curl -fsSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip" -o /tmp/maven.zip \
    && unzip -q /tmp/maven.zip -d /opt \
    && ln -s "/opt/apache-maven-${MAVEN_VERSION}/bin/mvn" /usr/local/bin/mvn

WORKDIR /workspace
