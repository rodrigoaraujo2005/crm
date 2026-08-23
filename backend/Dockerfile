# ---------------------------------------------------------------------------
# Backend — Java 21 / Spring Boot
# Build multi-stage: compila com Maven, roda numa imagem JRE slim sem Maven,
# sem código-fonte e com usuário não-root.
# ---------------------------------------------------------------------------

# --- Stage 1: build --------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Camada de dependências separada: só re-baixa quando o pom.xml muda.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests \
    && mv target/*.jar target/app.jar

# --- Stage 2: runtime ------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Segurança: processo não roda como root.
RUN addgroup -S app && adduser -S -G app app \
    && apk add --no-cache curl

COPY --from=build --chown=app:app /build/target/app.jar /app/app.jar

USER app
EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport"

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=10 \
    CMD curl -fsS http://127.0.0.1:8080/api/actuator/health/readiness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
