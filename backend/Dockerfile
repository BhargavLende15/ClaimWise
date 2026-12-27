# Build stage
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Runtime stage (includes Tesseract OCR for scanned PDFs and image uploads)
FROM eclipse-temurin:21-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends tesseract-ocr tesseract-ocr-eng curl \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd --system claimwise && useradd --system --gid claimwise --home-dir /app claimwise
WORKDIR /app
RUN mkdir -p /app/data/uploads && chown -R claimwise:claimwise /app

COPY --from=build --chown=claimwise:claimwise /app/target/claimwise-backend-*.jar /app/app.jar

USER claimwise
ENV DOCUMENT_STORAGE_PATH=/app/data/uploads \
    SERVER_PORT=8081

EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl -fsS http://localhost:${SERVER_PORT}/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-Duser.timezone=UTC", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
