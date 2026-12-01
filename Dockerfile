# syntax=docker/dockerfile:1

# ---------- Stage 1: build the jar with the full JDK ----------
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

# Copy the Maven wrapper and pom first so dependencies are cached
# as a separate layer and only re-downloaded when pom.xml changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Copy the source and package. Tests are skipped here because the
# CI pipeline already runs them before the image is built.
COPY src src
RUN ./mvnw -B -q package -DskipTests && cp target/*.jar app.jar

# ---------- Stage 2: small runtime image with only the JRE ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Apply Alpine security fixes released after the base image was built (e.g. OpenSSL).
RUN apk upgrade --no-cache

# Run as an unprivileged user instead of root.
RUN addgroup -S app && adduser -S app -G app
COPY --from=build --chown=app:app /workspace/app.jar app.jar
USER app

EXPOSE 8080

# Let the JVM size its heap from the container's memory limit.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

# Docker marks the container unhealthy if Actuator's health check fails.
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
