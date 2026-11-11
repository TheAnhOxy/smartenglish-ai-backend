# syntax=docker/dockerfile:1
# =====================================================================
# notification-service — multi-stage build (dùng chung mẫu cho mọi Spring Boot service)
# Build được trên GitHub Actions: không phụ thuộc .mvn/ hay JAR build sẵn.
# =====================================================================

# Stage 1: Build
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Cache dependencies (chỉ chạy lại khi pom.xml đổi)
COPY pom.xml .
# Thư viện tải thẳng vào layer (không dùng cache mount): GitHub Actions chỉ giữ layer,
# cache mount rỗng ở mỗi lần chạy nên bước package không tìm thấy thư viện.
RUN mvn dependency:go-offline -B -q

COPY src/ src/
RUN mvn package -DskipTests -B -q

# Stage 2: Runtime (JRE Alpine)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
COPY --from=builder /app/target/*.jar app.jar
USER appuser

EXPOSE 8086

# Mặc định tiết kiệm RAM; có thể ghi đè bằng biến JAVA_TOOL_OPTIONS trong compose
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx200m -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:MaxDirectMemorySize=64m -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=20s --timeout=5s --start-period=180s --retries=5     CMD wget -qO- http://localhost:8086/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
