# ─── Wishlist Service ──────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="BookNest Team"
LABEL service="wishlist-service"

WORKDIR /app

COPY target/wishlist-service-1.0.0.jar app.jar

EXPOSE 8088

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD wget -qO- http://localhost:8088/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
