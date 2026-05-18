# ─── Order Service ─────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="BookNest Team"
LABEL service="order-service"

WORKDIR /app

COPY target/order-service-1.0.0.jar app.jar

EXPOSE 8084

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD wget -qO- http://localhost:8084/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
