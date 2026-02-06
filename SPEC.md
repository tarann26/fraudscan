# FraudScan — Technical Specification

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.x (Spring MVC, Spring Data JPA, Spring Kafka) |
| Database | PostgreSQL 15 |
| Message Bus | Apache Kafka 3.x |
| Frontend | Vue.js 3 (Vite, Vue Router, Pinia, Axios) |
| Build Tool | Maven 3.9 |
| Containerization | Docker + Docker Compose |
| CI | GitHub Actions |

---

## Feature List

1. **Claim Event Consumer** — Spring Kafka listener on `claims.events` topic; deserializes JSON payloads and triggers the scoring pipeline.
2. **Rule-Based Scoring Engine** — Pluggable rules (duplicate VIN, high repair cost, short time-to-claim) each contribute a weighted partial score; composite score maps to LOW / MEDIUM / HIGH severity.
3. **REST Alert API** — Three endpoints: manual claim ingest, paginated alert retrieval with severity filter, and alert resolution with audit timestamp.
4. **PostgreSQL Persistence** — `claims`, `alert_events`, and `score_breakdowns` tables; DDL includes indexes and a window-function query for duplicate detection.
5. **Vue.js Analyst Dashboard** — SPA with live alert feed, per-claim score breakdown panel, and resolve action.

---

## File / Folder Structure

```
fraudscan/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/fraudscan/
│   │   │   │   ├── FraudScanApplication.java
│   │   │   │   ├── consumer/
│   │   │   │   │   └── ClaimEventConsumer.java
│   │   │   │   ├── scoring/
│   │   │   │   │   ├── ScoringEngine.java
│   │   │   │   │   └── rules/
│   │   │   │   │       ├── DuplicateVinRule.java
│   │   │   │   │       ├── HighRepairCostRule.java
│   │   │   │   │       └── ShortTimeToClaimRule.java
│   │   │   │   ├── api/
│   │   │   │   │   └── AlertController.java
│   │   │   │   ├── model/
│   │   │   │   │   ├── Claim.java
│   │   │   │   │   └── AlertEvent.java
│   │   │   │   └── repository/
│   │   │   │       ├── ClaimRepository.java
│   │   │   │       └── AlertRepository.java
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── schema.sql
│   │   └── test/
│   │       └── java/com/fraudscan/
│   │           ├── scoring/ScoringEngineTest.java
│   │           └── api/AlertControllerTest.java
│   ├── pom.xml
│   └── Dockerfile
├── frontend/
│   ├── src/
│   │   ├── main.js
│   │   ├── router/index.js
│   │   ├── stores/alerts.js
│   │   ├── views/
│   │   │   ├── AlertFeed.vue
│   │   │   └── AlertDetail.vue
│   │   └── components/
│   │       └── ScoreBreakdown.vue
│   ├── package.json
│   └── vite.config.js
├── docker-compose.yml
├── .github/
│   └── workflows/
│       └── ci.yml
└── docs/
    └── decisions/
        ├── ADR-001-postgres-over-aurora-oracle.md
        ├── ADR-002-kafka-over-storm.md
        ├── ADR-003-rest-over-graphql.md
        ├── ADR-004-db-config-over-redis-cache.md
        └── ADR-005-kubernetes-future.md
```

**Source file count:** Backend = 9, Frontend = 6 (within Full-stack limits)

---

## Dependencies

### Backend (`pom.xml`)

```xml
spring-boot-starter-web
spring-boot-starter-data-jpa
spring-kafka
postgresql (JDBC driver)
spring-boot-starter-test
```

### Frontend (`package.json`)

```
vue@3
vue-router@4
pinia
axios
vite
@vitejs/plugin-vue
```

---

## How to Run

### Prerequisites
- Docker + Docker Compose

### Start all services

```bash
docker-compose up --build
```

This starts:
- PostgreSQL on port `5432`
- Kafka + Zookeeper on port `9092`
- Spring Boot API on port `8080`
- Vue.js dev server on port `5173`

### Run backend tests only

```bash
cd backend && mvn test
```

### Manual claim ingest (smoke test)

```bash
curl -X POST http://localhost:8080/api/claims \
  -H "Content-Type: application/json" \
  -d '{"vin":"1HGBH41JXMN109186","repairCost":12000,"daysSinceLoss":1}'
```

### View alerts

```bash
curl "http://localhost:8080/api/alerts?severity=HIGH&page=0"
```
