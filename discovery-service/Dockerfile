# =====================================================================
# Stage 1: Build — dùng image Maven Alpine tích hợp sẵn Maven & JDK 21
# =====================================================================
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Copy pom.xml để cache dependencies
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn dependency:go-offline -B -q

# Copy source và build JAR
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 \
    mvn package -DskipTests -B -q

# =====================================================================
# Stage 2: Runtime — dùng JRE Alpine siêu nhẹ
# =====================================================================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8761

ENTRYPOINT ["java", "-jar", \
  "-Xms64m", "-Xmx128m", \
  "-XX:+UseG1GC", \
  "app.jar"]
