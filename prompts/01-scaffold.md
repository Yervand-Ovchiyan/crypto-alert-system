# Prompt 01: scaffold the modules and Docker Compose

## Goal

Get the whole system skeleton running with one command before any business logic: five Maven modules, three tiny services, RabbitMQ, and Docker Compose. Classmates lost the most time on Docker and RabbitMQ setup, so this step makes it work first.

## Read first

* `CLAUDE.md`
* `docs/design-decisions.md` sections 2, 3, 6, 10, 15
* Skills `spring-boot-4-notes` and `rabbitmq-conventions`

## Tasks

1. Look up the latest Spring Boot 4.1.x patch release. Create the parent pom (group `com.ovchiyan`, artifact `crypto-alert-system`, packaging `pom`) with the Maven wrapper at the root and `<maven.compiler.release>21</maven.compiler.release>`. Add the five modules: `common`, `price-service`, `alert-service`, `notification-service`, `acceptance-tests`.
2. `common`: a plain jar module (no Spring Boot app). Add the `MessagingNames` constants class with every exchange, queue, and routing key prefix from section 6.
3. Each service: a Spring Boot app on its port (8081, 8082, 8083) with Spring MVC, Actuator health, Spring AMQP, Spring Data JPA, and H2. Each service declares its part of the RabbitMQ topology from section 6 using `Declarables`, so on startup the exchanges, queues, and bindings appear in RabbitMQ. No publishing or consuming yet.
4. Profiles for each service: default (RabbitMQ on localhost, H2 file under `./data`), `docker` (RabbitMQ host `rabbitmq`, H2 file under `/data`), and `test` (in memory H2, listener auto startup off).
5. `acceptance-tests`: an empty module whose tests run only under the Maven profile `acceptance`. Add one placeholder test that checks the three health endpoints, so the profile can be tried.
6. A two stage Dockerfile per service as described in section 10, a `.dockerignore`, and `.gitattributes` with LF endings for `mvnw` and `*.sh`. Check that the image tags exist.
7. `docker-compose.yml` with the four containers, the RabbitMQ health check, `depends_on` with `condition: service_healthy`, the three named volumes, the `docker` profile on each service, and health checks on each service using the Actuator endpoint.
8. `docker-compose.demo.yml` override as described in section 10. The sample source does not exist yet, so for now it only sets the variables and the demo database files.
9. `.gitignore` for Java, Maven, IDE files, `data/`, and `tools/`.
10. `.github/workflows/ci.yml`: on push and pull request, Temurin JDK 25, `./mvnw -B verify` (acceptance profile not active).
11. A short `README.md` skeleton: title, one line description, requirements (Docker Desktop), run command, demo command, stop and wipe commands, the URLs from section 15, unit test command. Leave "Docs" as a heading with "Coming soon." Follow `ero-writing-style`.

## Done when

* `./mvnw verify` passes.
* `docker compose up --build` starts all four containers and `docker compose ps` shows all of them healthy.
* The RabbitMQ management page shows exchanges `crypto.prices`, `crypto.alerts`, `crypto.dlx`, both consumer queues, and both `.dlq` queues, with the dead letter arguments on the consumer queues.
* http://localhost:8081/actuator/health, 8082, and 8083 all return UP.
* With the stack up, `./mvnw verify -Pacceptance` passes the placeholder test.
* The demo command also starts cleanly.
* `docker compose down` stops everything. The step report lists the exact Spring Boot version and image tags used, and how long the first build took.

## Stop

Print the step report and follow the commit protocol in `CLAUDE.md`.
