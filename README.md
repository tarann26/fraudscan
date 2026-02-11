# FraudScan

An event-driven fraud detection system that ingests insurance claims via Apache Kafka, scores them using configurable risk rules, and surfaces high-risk alerts through a REST API and Vue.js analyst dashboard.

## Problem Solved

Insurance fraud costs billions annually. Manual claim review is slow and labor-intensive. **FraudScan** automates the initial risk assessment phase by:

- **Ingesting claims in real-time** from claim events using Kafka, enabling low-latency processing
- **Scoring claims instantly** against configurable rules (duplicate VINs, unusual repair costs, quick time-to-claim)
- **Surfacing risk insights** via REST API and a live analyst dashboard, prioritizing high-risk cases
- **Maintaining audit trails** with resolved alerts and scoring breakdowns for compliance and trend analysis

This reduces analyst triage time and helps identify patterns that manual review alone would miss.

## Tech Stack

| Component | Technology | Why |
|-----------|-----------|-----|
| **Backend** | Java 17 + Spring Boot 3.x | Enterprise-grade, proven reliability; Spring Kafka & Data JPA provide seamless integration with async event processing and database persistence |
| **Message Bus** | Apache Kafka 3.x | Scales to millions of events/sec; enables event sourcing and replay for fraud pattern analysis |
| **Database** | PostgreSQL 15 | Strong JSON support for flexible claim schemas; window functions detect fraud patterns (duplicates, trends); SQL audit queries are transparent vs. opaque caches |
| **Frontend** | Vue.js 3 (Vite, Pinia, Axios) | Fast dev experience; Pinia state management is lightweight; Axios handles API integration cleanly |
| **Build & Deploy** | Maven (backend), npm (frontend), Docker Compose | Maven is standard for Java microservices; Docker Compose provides local parity with production deployment targets |
| **CI/CD** | GitHub Actions | Native to GitHub; `mvn test` runs on every push to catch regressions early |

## Setup Instructions

### Prerequisites

- **Docker** and **Docker Compose** (easiest path for all platforms)
- OR separately: Java 17+, Maven 3.9+, Node 20+, PostgreSQL 15, Kafka 3.x

### Quick Start (Docker Compose)

```bash
# Clone and navigate
git clone https://github.com/yourusername/fraudscan.git
cd fraudscan

# Start all services
docker-compose up --build
```

This starts:
- **PostgreSQL** on `localhost:5432` (db: `fraudscan`, user: `fraudscan`, password: `fraudscan`)
- **Kafka** on `localhost:9092` (topic: `claims.events`)
- **Spring Boot API** on `http://localhost:8080`
- **Vue.js dashboard** on `http://localhost:5173`

### Verification

Once all services are healthy, test the API:

```bash
# Create a sample claim
curl -X POST http://localhost:8080/api/claims \
  -H "Content-Type: application/json" \
  -d '{"vin":"1HGBH41JXMN109186","repairCost":12000,"daysSinceLoss":1}'

# Retrieve HIGH severity alerts
curl "http://localhost:8080/api/alerts?severity=HIGH&page=0"

# Open dashboard
open http://localhost:5173
```

### Manual Backend Setup (without Docker)

```bash
# Install Java 17 and Maven
# Configure PostgreSQL locally (create db 'fraudscan')
# Configure Kafka locally

cd backend
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/fraudscan
export SPRING_DATASOURCE_USERNAME=fraudscan
export SPRING_DATASOURCE_PASSWORD=fraudscan
export SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9092

mvn spring-boot:run
```

### Manual Frontend Setup (without Docker)

```bash
cd frontend
npm install
npm run dev

# Opens http://localhost:5173
```

### Run Tests

```bash
cd backend
mvn test
```

Tests use H2 in-memory database and embedded Kafka, so no external services required.

## Usage Examples

### Ingest a Claim via REST API

```bash
curl -X POST http://localhost:8080/api/claims \
  -H "Content-Type: application/json" \
  -d '{
    "vin": "1HGBH41JXMN109186",
    "repairCost": 12000,
    "daysSinceLoss": 1
  }'
```

**Response:**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "claim": {
    "id": "...",
    "vin": "1HGBH41JXMN109186",
    "repairCost": 12000,
    "daysSinceLoss": 1,
    "createdAt": "2026-03-11T04:30:35Z"
  },
  "compositeScore": 45,
  "severity": "HIGH",
  "status": "OPEN",
  "createdAt": "2026-03-11T04:30:35Z"
}
```

### Retrieve Paginated Alerts

```bash
# All alerts, page 0
curl "http://localhost:8080/api/alerts?page=0"

# HIGH severity only
curl "http://localhost:8080/api/alerts?severity=HIGH&page=0"

# MEDIUM or LOW severity
curl "http://localhost:8080/api/alerts?severity=MEDIUM&page=0"
```

### Resolve an Alert

```bash
curl -X PATCH http://localhost:8080/api/alerts/{id}/resolve
```

Sets status to `RESOLVED` and records resolution timestamp for audit.

### Kafka-Based Ingestion (Production)

Publish claim events to the `claims.events` topic:

```bash
# Using Kafka CLI
kafka-console-producer --bootstrap-server localhost:9092 --topic claims.events
# Then type JSON claim objects, one per line:
{"vin":"1HGBH41JXMN109186","repairCost":12000,"daysSinceLoss":1}
```

The consumer automatically processes each message, scores it, and persists the alert.

### Vue Dashboard

1. Open `http://localhost:5173`
2. **Alert Feed**: View all alerts, filter by severity (LOW/MEDIUM/HIGH)
3. **Alert Detail**: Click a VIN to see full claim metadata and scoring breakdown
4. **Resolve Action**: Mark alerts as resolved from the detail page

## Project Structure

```
fraudscan/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/fraudscan/
│   │   │   │   ├── FraudScanApplication.java       # Spring Boot entry point
│   │   │   │   ├── api/
│   │   │   │   │   ├── AlertController.java        # REST endpoints: POST /api/claims, GET /api/alerts, PATCH /api/alerts/{id}/resolve
│   │   │   │   │   └── ClaimRequest.java           # Request DTO
│   │   │   │   ├── consumer/
│   │   │   │   │   └── ClaimEventConsumer.java     # Kafka listener on claims.events topic
│   │   │   │   ├── model/
│   │   │   │   │   ├── Claim.java                  # JPA entity: insurance claim payload
│   │   │   │   │   └── AlertEvent.java             # JPA entity: fraud alert with scoring results
│   │   │   │   ├── repository/
│   │   │   │   │   ├── ClaimRepository.java        # Spring Data JPA for claim CRUD
│   │   │   │   │   └── AlertRepository.java        # Spring Data JPA for alert queries (with severity filter)
│   │   │   │   └── scoring/
│   │   │   │       ├── ScoringEngine.java          # Pluggable rule engine: evaluates claim against rules, maps score to severity
│   │   │   │       └── rules/
│   │   │   │           ├── ScoringRule.java        # Interface for pluggable rules
│   │   │   │           ├── DuplicateVinRule.java   # Detects duplicate VINs within 30 days (queries claim history)
│   │   │   │           ├── HighRepairCostRule.java # Flags repair cost >$10k deviation from historical median
│   │   │   │           └── ShortTimeToClaimRule.java # Flags claims <5 days post-loss
│   │   │   └── resources/
│   │   │       ├── application.yml                 # Spring config (Kafka, datasource, server port)
│   │   │       └── schema.sql                      # DDL: claims, alert_events tables with indexes
│   │   └── test/
│   │       └── java/com/fraudscan/
│   │           ├── api/AlertControllerTest.java    # REST endpoint tests (mock repository)
│   │           ├── scoring/ScoringEngineTest.java  # Scoring rule tests with test claims
│   │           ├── repository/RepositoryLayerTest.java  # JPA query tests
│   │           └── ci/CiArtifactsTest.java         # CI/CD artifact validation
│   ├── pom.xml                                      # Maven dependencies: Spring Boot, Kafka, PostgreSQL, test libraries
│   └── Dockerfile                                   # Multi-stage build: packages JAR and runs on OpenJDK 17
├── frontend/
│   ├── src/
│   │   ├── main.js                                 # Vue app entry point
│   │   ├── App.vue                                 # Root component
│   │   ├── router/index.js                         # Vue Router: /alerts (feed), /alerts/:id (detail)
│   │   ├── stores/alerts.js                        # Pinia store: fetchAlerts, fetchAlertById, resolveAlert actions
│   │   ├── views/
│   │   │   ├── AlertFeed.vue                       # List view: severity filter, pagination, VIN links
│   │   │   └── AlertDetail.vue                     # Detail view: claim metadata, score breakdown, resolve button
│   │   ├── components/
│   │   │   └── ScoreBreakdown.vue                  # Display per-rule score contributions
│   │   └── tests/unit/
│   │       └── alerts.test.js                      # Pinia store tests
│   ├── package.json                                # Dependencies: Vue 3, Vue Router, Pinia, Axios, Vite
│   └── vite.config.js                              # Vite dev server config
├── docker-compose.yml                              # Orchestration: Postgres, Kafka, Zookeeper, Spring Boot, Node frontend
├── .github/
│   └── workflows/
│       └── ci.yml                                  # GitHub Actions: runs mvn test on every push
├── docs/
│   └── decisions/
│       ├── ADR-001-postgres-over-aurora-oracle.md
│       ├── ADR-002-kafka-over-storm.md
│       ├── ADR-003-rest-over-graphql.md
│       ├── ADR-004-db-config-over-redis-cache.md
│       └── ADR-005-kubernetes-future.md
├── SPEC.md                                         # Technical specification
├── IDEA.md                                         # Project concept and keywords
└── README.md                                        # This file
```

### Key Files Explained

- **AlertController.java**: Defines REST endpoints. `POST /api/claims` receives a claim JSON, saves it, runs it through the scoring engine, and returns the alert. `GET /api/alerts` supports pagination and severity filtering (calls the repository's custom `findBySeverityOrderByCreatedAtDesc` query). `PATCH /api/alerts/{id}/resolve` updates the alert status and logs the resolution timestamp.

- **ClaimEventConsumer.java**: A Spring component listening on the Kafka `claims.events` topic. Each message is deserialized into a Claim object, saved to the database, scored, and logged.

- **ScoringEngine.java**: Iterates through all `ScoringRule` implementations, accumulates partial scores, maps the total to a severity level (LOW/MEDIUM/HIGH), and saves the result as an AlertEvent.

- **schema.sql**: Defines the `claims` and `alert_events` tables with indexes on `vin` and `severity` for fast filtering. Includes a window function query for trend analysis (e.g., detecting duplicate claims over 30-day windows).

- **AlertFeed.vue**: Main UI view. Displays alerts in a table with severity badges, links to detail page, and a filter dropdown for severity.

- **Pinia Store (alerts.js)**: Manages global alert state (`alerts`, `currentAlert`, `loading`, `error`) and async actions (`fetchAlerts`, `fetchAlertById`, `resolveAlert`) that call the backend API.

## Troubleshooting

### Docker Compose Won't Start

**Issue**: `Error response from daemon: failed to find image...`

**Solution**: Ensure Docker Desktop is running and you have internet access. Run:
```bash
docker-compose pull  # Downloads latest images
docker-compose up --build
```

### PostgreSQL Connection Refused

**Issue**: `org.postgresql.util.PSQLException: Connection to localhost:5432 refused`

**Cause**: PostgreSQL service is not running or incorrect credentials.

**Solutions**:
- **Docker**: Check `docker-compose.yml` environment variables. Default: user `fraudscan`, password `fraudscan`, db `fraudscan`.
- **Local install**: Start PostgreSQL:
  ```bash
  # macOS (if installed via Homebrew)
  brew services start postgresql@15

  # Linux
  sudo systemctl start postgresql
  ```
- **Verify credentials**:
  ```bash
  psql -h localhost -U fraudscan -d fraudscan -c "SELECT 1;"
  ```

### Kafka Connection Timeout

**Issue**: `org.apache.kafka.common.KafkaException: org.apache.kafka.common.errors.TimeoutException: Timed out waiting for a node assignment`

**Cause**: Kafka broker is not reachable or hasn't finished starting.

**Solutions**:
- **Docker**: Wait for the `kafka` service health check to pass (may take 30 seconds):
  ```bash
  docker-compose logs kafka  # Watch for "started ..."
  ```
- **Local install**: Ensure Kafka is running on `localhost:9092`:
  ```bash
  kafka-topics --bootstrap-server localhost:9092 --list
  ```
- **Port conflict**: If 9092 is in use, either kill the process or modify `docker-compose.yml`:
  ```yaml
  kafka:
    ports:
      - "9093:9092"  # Change external port
  ```
  Update `SPRING_KAFKA_BOOTSTRAP_SERVERS` to `localhost:9093` in the backend environment.

### Tests Fail with "Cannot find a match for template parameter T"

**Issue**: Compilation error in `mvn test`

**Cause**: Usually a dependency version mismatch with Spring Data JPA.

**Solution**: Update Maven and clear cache:
```bash
cd backend
mvn clean
mvn -U clean test
```

### Frontend Vite Dev Server Shows Blank Page

**Issue**: `http://localhost:5173` displays nothing or shows 404

**Cause**: Frontend failed to compile or API proxy is misconfigured.

**Solutions**:
- Check browser console for errors: Open DevTools (F12) → Console tab.
- Verify backend is running:
  ```bash
  curl http://localhost:8080/actuator/health
  ```
  Should return `{"status":"UP"}`.
- **API proxy issue**: Ensure `frontend/vite.config.js` has:
  ```javascript
  server: {
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
  ```
- Rebuild frontend:
  ```bash
  cd frontend
  rm -rf node_modules package-lock.json
  npm install
  npm run dev
  ```

### Alerts Not Appearing in Dashboard

**Issue**: Dashboard shows "No alerts" even after ingesting claims

**Cause**: Claims were ingested but not scored, or API endpoint is returning empty results.

**Solutions**:
- **Check database**: Connect to PostgreSQL and query directly:
  ```bash
  psql -h localhost -U fraudscan -d fraudscan
  SELECT COUNT(*) FROM claims;
  SELECT COUNT(*) FROM alert_events;
  ```
  If counts are 0, claims were never persisted.

- **Check backend logs**: If using Docker:
  ```bash
  docker-compose logs backend
  ```
  Look for error lines starting with `ERROR` or `Exception`.

- **Test REST API**: Bypass the frontend and call the API directly:
  ```bash
  curl "http://localhost:8080/api/alerts"
  ```
  Should return a paginated list of alerts.

- **Re-ingest a claim**: To confirm the pipeline is working:
  ```bash
  curl -X POST http://localhost:8080/api/claims \
    -H "Content-Type: application/json" \
    -d '{"vin":"TEST123","repairCost":5000,"daysSinceLoss":10}'
  ```

### High CPU Usage from Kafka/Zookeeper

**Issue**: Docker containers consuming excessive CPU

**Cause**: Zookeeper or Kafka process misconfiguration or runaway consumer loop.

**Solution**: Restart services with clean state:
```bash
docker-compose down -v  # Remove volumes
docker-compose up --build
```

The `-v` flag erases Kafka offset history, forcing a fresh start.

### Port Already in Use

**Issue**: `Error starting userland proxy: listen tcp 0.0.0.0:5432: bind: address already in use`

**Cause**: Another service is already using the port.

**Solution**: Either stop the conflicting service or change the port in `docker-compose.yml`:
```yaml
postgres:
  ports:
    - "5433:5432"  # Use 5433 externally, 5432 internally

# Then update your backend connection string
# SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/fraudscan
```

### Duplicate VIN Rule Not Detecting Duplicates

**Issue**: Two claims with the same VIN are not triggering HIGH severity

**Cause**: Rule detection window or threshold configuration.

**Solution**: Check `DuplicateVinRule.java` window parameters:
```java
// Current: detects duplicates within 30 days (Instant.now().minus(30, ChronoUnit.DAYS))
// Adjust the timeframe if needed:
Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);  // Change 30 to another value
```

Also verify the score contribution:
```java
return compositeScore;  // Default is 30; adjust if needed
```

### Authentication / Authorization

**Current Status**: FraudScan **does not implement authentication**. All endpoints are public.

For production, add Spring Security:
```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

Then configure JWT or OAuth2 in `application.yml`.

---

## Next Steps

- **Scale the frontend**: Add export-to-CSV, bulk resolution, and filtering by date range
- **Add alerting**: Send Slack/email notifications when HIGH severity alerts are created
- **Machine learning**: Train a model to adjust rule weights based on historical false positive rates
- **Kubernetes deployment**: Use ADR-005 architecture for multi-region failover
- **GraphQL API**: Offer flexible query capabilities (see ADR-003)

---

## License

MIT (see LICENSE file for details)
