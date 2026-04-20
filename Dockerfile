# ============================================================
# SW-Services — Multi-Stage Docker Build
# Stage 1: Build the JAR using Maven (no local Maven needed)
# Stage 2: Run the JAR using a slim JRE image
# ============================================================

# ---- Stage 1: Builder ----
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /app

# Copy pom.xml first to leverage Docker layer caching for dependencies
COPY pom.xml .

# Download all dependencies (will be cached if pom.xml doesn't change)
RUN mvn dependency:resolve -B --no-transfer-progress || true

# Copy the full source code
COPY src ./src

# Build the JAR, skipping tests to speed up the build
RUN mvn clean package -DskipTests -B --no-transfer-progress

# ---- Stage 2: Runner ----
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Copy the built JAR from the builder stage
COPY --from=builder /app/target/sw-services-*.jar app.jar

# Expose the application port
EXPOSE 8091

# Set JVM options for container-friendly heap sizing
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseContainerSupport --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.util=ALL-UNNAMED"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
