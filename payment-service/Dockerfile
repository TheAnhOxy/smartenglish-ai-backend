# =====================================================================
# Runtime — dùng JRE Alpine siêu nhẹ với prebuilt JAR
# =====================================================================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

COPY target/payment-service-*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
