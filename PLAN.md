# FraudScan — Implementation Plan

## Task 1: Project Scaffold & Docker Infrastructure
**Depends on:** None
**Description:** Initialize the monorepo directory structure, Docker Compose configuration, and individual service Dockerfiles. Establish the base layout for `backend/` and `frontend/` directories.
**Deliverables:**
- `docker-compose.yml` (PostgreSQL, Kafka/Zookeeper, Spring Boot, Vue dev server)
- `backend/Dockerfile`
- `frontend/vite.config.js`
- Skeleton `backend/src/main/resources/application.yml`

## Task 2: Backend Data Models, Schema & Repository Layer
**Depends on:** Task 1
**Description:** Define JPA entities (`Claim`, `AlertEvent`), Spring Data repositories, and the PostgreSQL DDL (`schema.sql`) with indexes and the duplicate-VIN window-function query.
**Deliverables:**
- `backend/src/main/java/com/fraudscan/model/Claim.java`
- `backend/src/main/java/com/fraudscan/model/AlertEvent.java`
- `backend/src/main/java/com/fraudscan/repository/ClaimRepository.java`
- `backend/src/main/java/com/fraudscan/repository/AlertRepository.java`
- `backend/src/main/resources/schema.sql`
- `backend/src/main/java/com/fraudscan/FraudScanApplication.java`

## Task 3: Rule-Based Scoring Engine & Kafka Consumer
**Depends on:** Task 2
**Description:** Implement the three pluggable scoring rules (duplicate VIN, high repair cost, short time-to-claim), the composite `ScoringEngine`, and the Spring Kafka `ClaimEventConsumer` that deserializes payloads and triggers scoring.
**Deliverables:**
- `backend/src/main/java/com/fraudscan/scoring/rules/DuplicateVinRule.java`
- `backend/src/main/java/com/fraudscan/scoring/rules/HighRepairCostRule.java`
- `backend/src/main/java/com/fraudscan/scoring/rules/ShortTimeToClaimRule.java`
- `backend/src/main/java/com/fraudscan/scoring/ScoringEngine.java`
- `backend/src/main/java/com/fraudscan/consumer/ClaimEventConsumer.java`

## Task 4: REST Alert API & Backend Tests
**Depends on:** Task 3
**Description:** Implement `AlertController` with the three endpoints (manual ingest, paginated alert retrieval with severity filter, alert resolution with audit timestamp). Add unit tests for the scoring engine and integration tests for the controller.
**Deliverables:**
- `backend/src/main/java/com/fraudscan/api/AlertController.java`
- `backend/src/test/java/com/fraudscan/scoring/ScoringEngineTest.java`
- `backend/src/test/java/com/fraudscan/api/AlertControllerTest.java`

## Task 5: Vue.js Analyst Dashboard
**Depends on:** Task 1
**Description:** Build the Vue 3 SPA with Pinia store for alert state, Vue Router routes, live alert feed view, per-claim score breakdown panel, and resolve action. Wire Axios calls to the backend REST API.
**Deliverables:**
- `frontend/src/main.js`
- `frontend/src/router/index.js`
- `frontend/src/stores/alerts.js`
- `frontend/src/views/AlertFeed.vue`
- `frontend/src/views/AlertDetail.vue`
- `frontend/src/components/ScoreBreakdown.vue`

## Task 6: CI Pipeline & Architecture Decision Records
**Depends on:** Task 1
**Description:** Set up the GitHub Actions CI workflow (build, test, Docker build steps) and write the five ADR documents capturing key architectural decisions.
**Deliverables:**
- `.github/workflows/ci.yml`
- `docs/decisions/ADR-001-postgres-over-aurora-oracle.md`
- `docs/decisions/ADR-002-kafka-over-storm.md`
- `docs/decisions/ADR-003-rest-over-graphql.md`
- `docs/decisions/ADR-004-db-config-over-redis-cache.md`
- `docs/decisions/ADR-005-kubernetes-future.md`
