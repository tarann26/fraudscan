# Task 2: Backend Data Models, Schema & Repository Layer

## System Overview

Task 2 defines the persistence foundation for FraudScan. It introduces JPA entities (`Claim`, `AlertEvent`), Spring Data JPA repositories with custom query methods, and the PostgreSQL DDL (`schema.sql`) including indexes and a window-function query for duplicate VIN detection. The `FraudScanApplication` entry point is also created here so the application can boot. All backend tasks depend on the entity and repository contracts defined here.

## Files to Implement

### backend/src/main/java/com/fraudscan/FraudScanApplication.java

**Responsibilities:**
- Spring Boot entry point annotated with `@SpringBootApplication`
- No custom logic — delegates everything to Spring auto-configuration

**Public Interface:**
```java
package com.fraudscan;

@SpringBootApplication
public class FraudScanApplication {
    public static void main(String[] args) {
        SpringApplication.run(FraudScanApplication.class, args);
    }
}
```

**Dependencies:** None

---

### backend/src/main/java/com/fraudscan/model/Claim.java

**Responsibilities:**
- JPA entity mapping to `claims` table
- Fields: `id` (UUID, generated), `vin` (String), `repairCost` (BigDecimal), `daysSinceLoss` (Integer), `createdAt` (Instant, auto-set)
- Expose getters/setters (or Lombok `@Data`)

**Public Interface:**
```java
package com.fraudscan.model;

@Entity
@Table(name = "claims")
public class Claim {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String vin;

    @Column(nullable = false)
    private BigDecimal repairCost;

    @Column(nullable = false)
    private Integer daysSinceLoss;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // getters and setters
}
```

**Dependencies:** None (root entity)

---

### backend/src/main/java/com/fraudscan/model/AlertEvent.java

**Responsibilities:**
- JPA entity mapping to `alert_events` table
- Fields: `id` (UUID, generated), `claim` (ManyToOne FK to `Claim`), `severity` (enum: LOW/MEDIUM/HIGH), `compositeScore` (Integer), `status` (enum: OPEN/RESOLVED), `createdAt` (Instant), `resolvedAt` (Instant, nullable)
- Inner enum or separate enum classes for `Severity` and `AlertStatus`

**Public Interface:**
```java
package com.fraudscan.model;

@Entity
@Table(name = "alert_events")
public class AlertEvent {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(nullable = false)
    private Integer compositeScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status;

    private Instant createdAt;
    private Instant resolvedAt;

    public enum Severity { LOW, MEDIUM, HIGH }
    public enum AlertStatus { OPEN, RESOLVED }

    // getters and setters
}
```

**Dependencies:**
- `Claim.java` (FK reference)

---

### backend/src/main/java/com/fraudscan/repository/ClaimRepository.java

**Responsibilities:**
- Spring Data JPA repository for `Claim`
- Custom query: find claims with same VIN within a rolling time window (for duplicate detection)

**Public Interface:**
```java
package com.fraudscan.repository;

public interface ClaimRepository extends JpaRepository<Claim, UUID> {
    /**
     * Returns all claims with the given VIN created within the last windowDays days,
     * excluding the claim with the given id.
     */
    @Query("SELECT c FROM Claim c WHERE c.vin = :vin AND c.id <> :excludeId AND c.createdAt >= :since")
    List<Claim> findDuplicateVinClaims(
        @Param("vin") String vin,
        @Param("excludeId") UUID excludeId,
        @Param("since") Instant since
    );
}
```

**Dependencies:**
- `Claim.java`

---

### backend/src/main/java/com/fraudscan/repository/AlertRepository.java

**Responsibilities:**
- Spring Data JPA repository for `AlertEvent`
- Support paginated retrieval filtered by severity
- Support retrieval by ID for resolve action

**Public Interface:**
```java
package com.fraudscan.repository;

public interface AlertRepository extends JpaRepository<AlertEvent, UUID> {
    /**
     * Returns a page of alert events matching the given severity, ordered by createdAt desc.
     */
    Page<AlertEvent> findBySeverityOrderByCreatedAtDesc(
        AlertEvent.Severity severity,
        Pageable pageable
    );

    /**
     * Returns all open alerts ordered by createdAt desc (no severity filter).
     */
    Page<AlertEvent> findByStatusOrderByCreatedAtDesc(
        AlertEvent.AlertStatus status,
        Pageable pageable
    );
}
```

**Dependencies:**
- `AlertEvent.java`

---

### backend/src/main/resources/schema.sql

**Responsibilities:**
- DDL for `claims`, `alert_events`, and `score_breakdowns` tables
- Indexes on `claims.vin`, `alert_events.severity`, `alert_events.status`
- Window-function query (as a SQL comment or view) for duplicate VIN detection across a rolling 30-day window

**Public Interface:**
```sql
CREATE TABLE IF NOT EXISTS claims (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    vin         VARCHAR(17) NOT NULL,
    repair_cost NUMERIC(12, 2) NOT NULL,
    days_since_loss INTEGER NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_claims_vin ON claims(vin);

CREATE TABLE IF NOT EXISTS alert_events (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    claim_id        UUID NOT NULL REFERENCES claims(id),
    severity        VARCHAR(10) NOT NULL CHECK (severity IN ('LOW','MEDIUM','HIGH')),
    composite_score INTEGER NOT NULL,
    status          VARCHAR(10) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','RESOLVED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at     TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_alerts_severity ON alert_events(severity);
CREATE INDEX IF NOT EXISTS idx_alerts_status   ON alert_events(status);

CREATE TABLE IF NOT EXISTS score_breakdowns (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_id    UUID NOT NULL REFERENCES alert_events(id),
    rule_name   VARCHAR(64) NOT NULL,
    partial_score INTEGER NOT NULL
);

-- Duplicate VIN window function query (used by DuplicateVinRule)
-- SELECT vin, COUNT(*) OVER (PARTITION BY vin ORDER BY created_at
--   RANGE BETWEEN INTERVAL '30 days' PRECEDING AND CURRENT ROW) AS vin_count_30d
-- FROM claims;
```

**Dependencies:** None (pure SQL)

## Dependency Contracts (Read-Only)

None — Task 2 defines the base contracts consumed by all other backend tasks.

## Test Expectations

### Unit Tests

- [ ] `test_claim_entity_fields`: Create a `Claim` with vin, repairCost, daysSinceLoss; assert all getters return the set values
- [ ] `test_claim_id_generated`: Persist a `Claim` via `ClaimRepository.save()`; assert `getId()` is non-null after save
- [ ] `test_alert_event_severity_enum`: `AlertEvent.Severity.valueOf("HIGH")` equals `AlertEvent.Severity.HIGH`; `valueOf("INVALID")` throws `IllegalArgumentException`
- [ ] `test_alert_event_status_enum`: `AlertEvent.AlertStatus.valueOf("OPEN")` returns OPEN; `valueOf("RESOLVED")` returns RESOLVED
- [ ] `test_find_duplicate_vin_claims_returns_matches`: Save two claims with same VIN within 30 days; `findDuplicateVinClaims` returns one result (excluding the querying claim)
- [ ] `test_find_duplicate_vin_claims_ignores_old`: Save a claim with same VIN older than 30 days; `findDuplicateVinClaims` returns empty list
- [ ] `test_find_alerts_by_severity_paginated`: Save 5 HIGH and 3 LOW alerts; query with severity=HIGH, page size 3; assert result has 3 items all with severity HIGH
- [ ] `test_find_alerts_by_status`: Save 3 OPEN and 2 RESOLVED alerts; query by status=OPEN; assert 3 results
- [ ] `test_schema_creates_tables`: On an in-memory H2 or embedded Postgres, `schema.sql` runs without error and all three tables exist
- [ ] `test_alert_references_claim`: Save a `Claim`, then save an `AlertEvent` referencing it; fetch alert and assert `getClaim().getId()` matches

### Test Data Requirements
- Use `@DataJpaTest` with embedded H2 (or Testcontainers PostgreSQL) for repository tests
- Sample Claim: `vin="1HGBH41JXMN109186"`, `repairCost=12000.00`, `daysSinceLoss=1`
- Sample AlertEvent: severity=HIGH, compositeScore=85, status=OPEN

### Mocking Requirements
- No external dependencies to mock (pure JPA/SQL layer)
- Use Spring's `@DataJpaTest` slice for isolation from Kafka and web layers
