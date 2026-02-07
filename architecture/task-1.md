# Task 1: Project Scaffold & Docker Infrastructure

## System Overview

Task 1 establishes the monorepo skeleton and container orchestration layer for FraudScan. It creates the `backend/` and `frontend/` directory trees, writes Docker Compose configuration to wire PostgreSQL, Kafka/Zookeeper, the Spring Boot API, and the Vue dev server together, and provides the base `application.yml` that downstream tasks extend with feature-specific config. All subsequent tasks depend on this scaffold.

## Files to Implement

### docker-compose.yml

**Responsibilities:**
- Define services: `postgres`, `zookeeper`, `kafka`, `backend`, `frontend`
- Set environment variables for Kafka bootstrap server, PostgreSQL credentials, and Spring datasource URL
- Expose ports: 5432 (Postgres), 9092 (Kafka), 8080 (API), 5173 (Vue dev server)
- Declare healthchecks so dependent services start only after dependencies are ready

**Public Interface:**
```yaml
# Services available at:
# postgres: port 5432 (POSTGRES_DB=fraudscan, POSTGRES_USER=fraudscan, POSTGRES_PASSWORD=fraudscan)
# kafka: port 9092 (KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://kafka:9092)
# backend: port 8080 (depends_on: postgres, kafka)
# frontend: port 5173 (depends_on: backend)
```

**Dependencies:**
- `backend/Dockerfile`
- `frontend/Dockerfile` (or Vite dev server command)

**Example Usage:**
```bash
docker-compose up --build
# All four services start in dependency order
```

---

### backend/Dockerfile

**Responsibilities:**
- Multi-stage build: Maven build stage then runtime JRE stage
- Copy compiled JAR from build stage to runtime image
- Expose port 8080, define ENTRYPOINT

**Public Interface:**
```dockerfile
FROM eclipse-temurin:17-jdk-alpine AS build
# maven build
FROM eclipse-temurin:17-jre-alpine
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/fraudscan.jar"]
```

**Dependencies:**
- `backend/pom.xml` (must exist before Docker build)

---

### backend/pom.xml

**Responsibilities:**
- Declare Java 17, Spring Boot 3.x parent BOM
- Include dependencies: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-kafka`, `postgresql`, `spring-boot-starter-test`
- Configure `spring-boot-maven-plugin` for fat JAR

**Public Interface:**
```xml
<groupId>com.fraudscan</groupId>
<artifactId>fraudscan-backend</artifactId>
<version>0.0.1-SNAPSHOT</version>
<packaging>jar</packaging>
```

**Dependencies:** None (root dependency manifest)

---

### backend/src/main/resources/application.yml

**Responsibilities:**
- Configure Spring datasource pointing to PostgreSQL (`jdbc:postgresql://postgres:5432/fraudscan`)
- Configure Kafka bootstrap servers (`kafka:9092`) and consumer group (`fraudscan-group`)
- Define scoring thresholds as configurable properties (e.g., `scoring.repair-cost-threshold: 10000`, `scoring.time-to-claim-days: 3`)
- Set `spring.sql.init.mode: always` so `schema.sql` is executed on startup

**Public Interface:**
```yaml
spring:
  datasource:
    url: jdbc:postgresql://postgres:5432/fraudscan
    username: fraudscan
    password: fraudscan
  jpa:
    hibernate:
      ddl-auto: validate
  sql:
    init:
      mode: always
  kafka:
    bootstrap-servers: kafka:9092
    consumer:
      group-id: fraudscan-group
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.apache.kafka.common.serialization.StringDeserializer

scoring:
  repair-cost-threshold: 10000
  time-to-claim-days: 3
  duplicate-vin-window-days: 30
```

**Dependencies:** None

---

### frontend/vite.config.js

**Responsibilities:**
- Configure Vite with `@vitejs/plugin-vue`
- Set dev server port to 5173
- Proxy `/api` requests to `http://backend:8080` (or `http://localhost:8080` for local dev)

**Public Interface:**
```js
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
})
```

**Dependencies:** `frontend/package.json`

---

### frontend/package.json

**Responsibilities:**
- Declare Vue 3, vue-router@4, pinia, axios, vite, @vitejs/plugin-vue dependencies
- Define `dev`, `build`, `preview` scripts

**Public Interface:**
```json
{
  "name": "fraudscan-frontend",
  "version": "0.0.1",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  }
}
```

**Dependencies:** None

## Dependency Contracts (Read-Only)

None — Task 1 has no upstream task dependencies.

## Test Expectations

### Unit Tests
- [ ] `test_docker_compose_valid`: `docker-compose config` exits 0 (valid YAML, all services defined)
- [ ] `test_postgres_service_has_healthcheck`: `postgres` service includes a `healthcheck` using `pg_isready`
- [ ] `test_kafka_service_exposes_9092`: kafka service maps host port 9092
- [ ] `test_backend_depends_on_postgres_and_kafka`: `backend` service lists both as dependencies
- [ ] `test_application_yml_has_datasource`: `application.yml` contains `spring.datasource.url`
- [ ] `test_application_yml_has_kafka_config`: `application.yml` contains `spring.kafka.bootstrap-servers`
- [ ] `test_scoring_thresholds_present`: `application.yml` contains `scoring.repair-cost-threshold` and `scoring.time-to-claim-days`
- [ ] `test_pom_has_required_dependencies`: `pom.xml` includes spring-web, spring-data-jpa, spring-kafka, postgresql driver, spring-boot-test
- [ ] `test_frontend_package_json_has_vue3`: `package.json` lists `vue` version `^3`
- [ ] `test_vite_config_has_proxy`: `vite.config.js` configures `/api` proxy

### Test Data Requirements
- No runtime fixtures needed; tests validate file structure and configuration content

### Mocking Requirements
- Docker daemon not required; validate `docker-compose.yml` with config parsing only
- Tests are file-content assertions (YAML/JSON parsing)
