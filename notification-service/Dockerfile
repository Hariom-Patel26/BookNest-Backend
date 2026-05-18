# ─── Notification Service ──────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="BookNest Team"
LABEL service="notification-service"

WORKDIR /app

COPY target/notification-service-1.0.0.jar app.jar

EXPOSE 8087

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD wget -qO- http://localhost:8087/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
