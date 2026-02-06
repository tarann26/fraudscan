# FraudScan

## Concept

FraudScan is an event-driven fraud detection service built with Java Spring Boot that ingests claim events from a Kafka topic, scores them using configurable risk rules, and exposes fraud alerts through a REST API. A lightweight Vue.js dashboard surfaces high-risk claims in real time, allowing analysts to review flagged events, inspect scoring breakdowns, and mark alerts as resolved. PostgreSQL stores claim metadata and alert history, enabling SQL-based trend queries and audit trails across the full claims lifecycle.

## Why This Fits the Role

CCC's Fraud Solution platform is described as an enterprise-scale, event-driven system that consumes events, scores claims, and surfaces risk insights. FraudScan mirrors that architecture at a focused scope: Kafka for event ingestion, Spring Boot REST services for the alert API, PostgreSQL for persistence, and Vue.js for the analyst-facing UI — exactly the stack listed in the job requirements.

## Key Features

1. **Kafka-Driven Claim Ingestion** — A Spring Kafka consumer listens on a `claims.events` topic, deserializes claim payloads, and passes them through a scoring pipeline. Supports configurable consumer groups and offset management to simulate real-time fraud signal processing.

2. **Rule-Based Risk Scoring Engine** — A pluggable Java scoring engine evaluates each claim against weighted rules (duplicate VIN, high repair cost deviation, short time-to-claim). Each rule contributes a partial score; the composite score determines alert severity (LOW / MEDIUM / HIGH).

3. **REST Alert API** — Three Spring Boot endpoints: `POST /api/claims` (manual ingest for testing), `GET /api/alerts?severity=HIGH&page=0` (paginated alert retrieval with SQL filtering), and `PATCH /api/alerts/{id}/resolve` (status update with audit timestamp). Follows standard J2EE servlet patterns through Spring MVC.

4. **PostgreSQL Persistence with Audit Trail** — Schema includes `claims`, `alert_events`, and `score_breakdowns` tables. Queries use window functions to detect duplicate patterns and aggregate scores over rolling time windows, demonstrating practical SQL beyond simple CRUD.

5. **Vue.js Analyst Dashboard** — Single-page interface showing a live alert feed, per-claim score breakdown panel, and a resolve action. Consumes the REST API with Axios; uses Vue Router for alert detail views and Pinia for local alert state.

## Keyword Coverage Report

### Tier 1 — Core Architecture
| Keyword | Justification |
|---|---|
| Java | Primary implementation language for all backend services |
| Spring Boot | Application framework; drives REST controllers, Kafka consumer, and DI |
| Spring (Spring MVC, Spring Data) | Used for controller layer and JPA repositories |
| PostgreSQL | Primary data store for claims, alerts, and audit records |
| Vue.js | Frontend framework for the analyst dashboard SPA |
| Kafka | Event bus for claim ingestion pipeline |
| REST / J2EE | API design follows REST conventions via Spring MVC (J2EE servlet container) |

### Tier 2 — Surface Integration
| Keyword | File / Artifact |
|---|---|
| Docker | `Dockerfile` + `docker-compose.yml` spinning up app, Postgres, and Kafka/Zookeeper |
| SQL (DDL + queries) | `schema.sql` with table definitions, indexes, and a window-function audit query |
| Maven | `pom.xml` managing Spring Boot, Kafka, and Postgres dependencies |
| GitHub Actions CI | `.github/workflows/ci.yml` running `mvn test` on push |
| application.yml | Spring config for Kafka bootstrap servers, datasource, and scoring thresholds |

### Tier 3 — Documentation Only (ADRs)
| Technology | ADR Topic |
|---|---|
| MySQL Aurora | ADR-001: Postgres chosen over Aurora for local dev parity; Aurora noted as production equivalent |
| Oracle | ADR-001: Oracle excluded due to licensing cost and lack of Docker-friendly dev image |
| Apache Storm | ADR-002: Kafka chosen over Storm for simpler consumer model at this scale; Storm referenced for stateful topology alternative |
| GraphQL | ADR-003: REST chosen over GraphQL; GraphQL noted as viable for flexible alert filtering in a future iteration |
| Redis | ADR-004: In-memory rule cache considered; deferred in favor of DB-backed config for auditability |

### Not Covered
| Keyword | Reason |
|---|---|
| Angular / React | Vue.js selected as the single frontend framework per mutual exclusivity rule |
| AWS / Azure / GCP | No cloud deployment in scope; Docker Compose used for local parity |
| Kubernetes | Out of scope for intern project; noted in ADR-005 as deployment target post-MVP |
