# Build context is the repo root: docker compose builds with "context: ."

# Stage 1: build the jar with the Maven wrapper.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY mvnw ./
COPY .mvn .mvn
COPY pom.xml ./
# Maven reads every module listed in the parent pom, so the other module poms must exist.
COPY common/pom.xml common/
COPY price-service/pom.xml price-service/
COPY alert-service/pom.xml alert-service/
COPY notification-service/pom.xml notification-service/
COPY acceptance-tests/pom.xml acceptance-tests/
COPY common/src common/src
COPY notification-service/src notification-service/src
# The cache mount keeps downloaded dependencies between builds.
RUN --mount=type=cache,target=/root/.m2 chmod +x mvnw && ./mvnw -B -pl notification-service -am package -DskipTests

# Stage 2: run the jar on a smaller JRE image.
FROM eclipse-temurin:25-jre
# The JRE image has no curl. Docker Compose needs it for the health check.
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/notification-service/target/notification-service.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
