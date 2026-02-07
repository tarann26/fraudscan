# Task 6: CI Pipeline & Architecture Decision Records

## System Overview

Task 6 finalizes the project by establishing automated quality gates and documenting key architectural decisions. The GitHub Actions CI workflow runs Maven tests and Docker build verification on every push. The five ADR documents capture the reasoning behind choosing PostgreSQL over Aurora/Oracle, Kafka over Storm, REST over GraphQL, DB-backed config over Redis, and deferring Kubernetes. These artifacts demonstrate engineering rigor and make the project self-documenting.

## Files to Implement

### .github/workflows/ci.yml

**Responsibilities:**
- Trigger on `push` to any branch and `pull_request` to `main`
- Job 1 (`test`): checkout, set up JDK 17, run `mvn --batch-mode test` in `backend/`
- Job 2 (`docker-build`): checkout, run `docker-compose build` to verify images build correctly (no full `up`)
- Cache Maven `.m2` repository between runs

**Public Interface:**
```yaml
name: CI

on:
  push:
    branches: ['**']
  pull_request:
    branches: [main]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Cache Maven packages
        uses: actions/cache@v4
        with:
          path: ~/.m2
          key: ${{ runner.os }}-m2-${{ hashFiles('**/pom.xml') }}
      - name: Run backend tests
        run: mvn --batch-mode test
        working-directory: backend

  docker-build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Build Docker images
        run: docker-compose build
```

**Dependencies:**
- `backend/pom.xml` (Task 1)
- `docker-compose.yml` (Task 1)
- `backend/Dockerfile` (Task 1)

---

### docs/decisions/ADR-001-postgres-over-aurora-oracle.md

**Responsibilities:**
- Document decision to use PostgreSQL 15 over MySQL Aurora and Oracle
- Context: local dev parity, no cloud dependency, licensing cost
- Consequences: Aurora noted as production-equivalent; Oracle excluded due to licensing

**Public Interface:**
```markdown
# ADR-001: PostgreSQL over MySQL Aurora and Oracle

## Status
Accepted

## Context
...

## Decision
Use PostgreSQL 15 running in Docker for local development and CI.

## Consequences
...
```

---

### docs/decisions/ADR-002-kafka-over-storm.md

**Responsibilities:**
- Document decision to use Apache Kafka over Apache Storm for event ingestion
- Context: simpler consumer model, Spring Kafka integration, stateless rule evaluation
- Consequences: Storm referenced as viable for stateful topology at higher scale

---

### docs/decisions/ADR-003-rest-over-graphql.md

**Responsibilities:**
- Document decision to use REST endpoints over GraphQL for the alert API
- Context: straightforward CRUD, Spring MVC familiarity, three well-defined operations
- Consequences: GraphQL noted as viable for flexible alert filtering in a future iteration

---

### docs/decisions/ADR-004-db-config-over-redis-cache.md

**Responsibilities:**
- Document decision to store scoring rule thresholds in `application.yml` (DB-backed in prod) over Redis
- Context: auditability, simplicity, rule changes require deployment (acceptable for V1)
- Consequences: Redis noted as in-memory cache alternative for high-throughput future iterations

---

### docs/decisions/ADR-005-kubernetes-future.md

**Responsibilities:**
- Document deferral of Kubernetes orchestration in favor of Docker Compose
- Context: intern project scope, local dev simplicity
- Consequences: Kubernetes noted as deployment target post-MVP for auto-scaling consumers and blue/green API deployments

## Dependency Contracts (Read-Only)

### From task-1: docker-compose.yml structure

The CI `docker-compose build` step requires that `docker-compose.yml` defines valid `build:` contexts for `backend` and `frontend` services. The workflow assumes the file exists at the repo root.

### From task-1: backend/pom.xml

The CI `mvn --batch-mode test` step requires that `pom.xml` exists at `backend/pom.xml` with the `spring-boot-maven-plugin` and test dependencies configured.

## Test Expectations

### Unit Tests

- [ ] `test_ci_yml_valid_yaml`: Parse `.github/workflows/ci.yml` as YAML; assert no parse errors
- [ ] `test_ci_yml_has_push_trigger`: Parsed YAML contains `on.push` key
- [ ] `test_ci_yml_has_pull_request_trigger`: Parsed YAML contains `on.pull_request.branches` including `main`
- [ ] `test_ci_yml_has_test_job`: `jobs.test` exists and contains a step running `mvn --batch-mode test`
- [ ] `test_ci_yml_has_docker_build_job`: `jobs.docker-build` exists and contains a step running `docker-compose build`
- [ ] `test_ci_yml_uses_java17`: `jobs.test` setup-java step specifies `java-version: '17'`
- [ ] `test_ci_yml_caches_m2`: `jobs.test` contains a cache step with path `~/.m2`
- [ ] `test_adr_001_exists_and_has_status`: `ADR-001-postgres-over-aurora-oracle.md` exists and contains "## Status"
- [ ] `test_adr_002_exists_and_mentions_kafka`: `ADR-002-kafka-over-storm.md` exists and contains "Kafka"
- [ ] `test_adr_003_exists_and_mentions_rest`: `ADR-003-rest-over-graphql.md` exists and contains "REST"
- [ ] `test_adr_004_exists_and_mentions_redis`: `ADR-004-db-config-over-redis-cache.md` exists and contains "Redis"
- [ ] `test_adr_005_exists_and_mentions_kubernetes`: `ADR-005-kubernetes-future.md` exists and contains "Kubernetes"
- [ ] `test_all_five_adrs_have_context_and_decision`: Each ADR contains both "## Context" and "## Decision" sections

### Test Data Requirements
- Tests are file-existence and content-assertion checks (no runtime dependencies)
- Parse YAML with `snakeyaml` or equivalent in a JUnit test, or use shell-based CI validation

### Mocking Requirements
- No mocks required — tests validate file content using file I/O and YAML/string parsing
- These tests can be implemented as a lightweight JUnit 5 test class that reads files from the project root using `Paths.get()`
