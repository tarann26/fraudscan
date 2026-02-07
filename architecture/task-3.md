# Task 3: Rule-Based Scoring Engine & Kafka Consumer

## System Overview

Task 3 implements the fraud detection brain of FraudScan. Three pluggable scoring rules (`DuplicateVinRule`, `HighRepairCostRule`, `ShortTimeToClaimRule`) each evaluate a `Claim` and return a weighted partial score. The `ScoringEngine` aggregates partial scores into a composite score and maps it to a severity level (LOW/MEDIUM/HIGH), then persists an `AlertEvent`. The `ClaimEventConsumer` is a Spring Kafka listener that deserializes incoming JSON payloads into `Claim` objects and delegates to the scoring engine. This task depends on the entity and repository contracts from Task 2.

## Files to Implement

### backend/src/main/java/com/fraudscan/scoring/rules/ScoringRule.java (interface)

**Responsibilities:**
- Define the pluggable contract that all rules implement
- Single method `evaluate(Claim claim)` returning an integer partial score (0–100)

**Public Interface:**
```java
package com.fraudscan.scoring.rules;

public interface ScoringRule {
    /**
     * Evaluate the claim and return a partial risk score (0–100).
     * 0 = no risk contribution from this rule.
     */
    int evaluate(Claim claim);

    /**
     * Human-readable rule name used in score_breakdowns.
     */
    String getRuleName();
}
```

**Dependencies:**
- `Claim.java` (from Task 2)

---

### backend/src/main/java/com/fraudscan/scoring/rules/DuplicateVinRule.java

**Responsibilities:**
- Query `ClaimRepository.findDuplicateVinClaims` for prior claims with same VIN in the last 30 days
- Return a partial score of 40 if at least one duplicate is found, 0 otherwise
- Rule name: `"DUPLICATE_VIN"`

**Public Interface:**
```java
package com.fraudscan.scoring.rules;

@Component
public class DuplicateVinRule implements ScoringRule {
    public DuplicateVinRule(ClaimRepository claimRepository,
                             @Value("${scoring.duplicate-vin-window-days}") int windowDays) { ... }

    @Override
    public int evaluate(Claim claim) { ... } // returns 40 or 0

    @Override
    public String getRuleName() { return "DUPLICATE_VIN"; }
}
```

**Dependencies:**
- `ScoringRule` (interface)
- `ClaimRepository` (from Task 2)
- `Claim.java` (from Task 2)
- `scoring.duplicate-vin-window-days` config property

---

### backend/src/main/java/com/fraudscan/scoring/rules/HighRepairCostRule.java

**Responsibilities:**
- Compare `claim.getRepairCost()` to a configurable threshold (default 10000)
- Return partial score of 30 if cost exceeds threshold, 0 otherwise
- Rule name: `"HIGH_REPAIR_COST"`

**Public Interface:**
```java
package com.fraudscan.scoring.rules;

@Component
public class HighRepairCostRule implements ScoringRule {
    public HighRepairCostRule(@Value("${scoring.repair-cost-threshold}") BigDecimal threshold) { ... }

    @Override
    public int evaluate(Claim claim) { ... } // returns 30 or 0

    @Override
    public String getRuleName() { return "HIGH_REPAIR_COST"; }
}
```

**Dependencies:**
- `ScoringRule` (interface)
- `Claim.java` (from Task 2)
- `scoring.repair-cost-threshold` config property

---

### backend/src/main/java/com/fraudscan/scoring/rules/ShortTimeToClaimRule.java

**Responsibilities:**
- Compare `claim.getDaysSinceLoss()` to a configurable threshold (default 3)
- Return partial score of 30 if days is less than or equal to threshold, 0 otherwise
- Rule name: `"SHORT_TIME_TO_CLAIM"`

**Public Interface:**
```java
package com.fraudscan.scoring.rules;

@Component
public class ShortTimeToClaimRule implements ScoringRule {
    public ShortTimeToClaimRule(@Value("${scoring.time-to-claim-days}") int thresholdDays) { ... }

    @Override
    public int evaluate(Claim claim) { ... } // returns 30 or 0

    @Override
    public String getRuleName() { return "SHORT_TIME_TO_CLAIM"; }
}
```

**Dependencies:**
- `ScoringRule` (interface)
- `Claim.java` (from Task 2)
- `scoring.time-to-claim-days` config property

---

### backend/src/main/java/com/fraudscan/scoring/ScoringEngine.java

**Responsibilities:**
- Accept a `List<ScoringRule>` injected by Spring (auto-collects all `ScoringRule` beans)
- Run all rules against a claim, collect partial scores and rule names
- Sum partial scores to produce a composite score
- Map composite score to severity: score < 30 → LOW, 30–59 → MEDIUM, ≥ 60 → HIGH
- Persist an `AlertEvent` (via `AlertRepository`) with the composite score and severity
- Persist a `ScoreBreakdown` record per rule (via direct `JdbcTemplate` or a `ScoreBreakdownRepository`)
- Return the persisted `AlertEvent`

**Public Interface:**
```java
package com.fraudscan.scoring;

@Service
public class ScoringEngine {
    public ScoringEngine(List<ScoringRule> rules,
                          ClaimRepository claimRepository,
                          AlertRepository alertRepository) { ... }

    /**
     * Score the given claim, persist the AlertEvent, and return it.
     * Claim must already be persisted (has a non-null id).
     */
    public AlertEvent score(Claim claim) { ... }

    /**
     * Map a composite score integer to a Severity enum value.
     */
    public AlertEvent.Severity mapSeverity(int compositeScore) { ... }
}
```

**Dependencies:**
- `ScoringRule` (interface)
- `DuplicateVinRule`, `HighRepairCostRule`, `ShortTimeToClaimRule` (injected as List<ScoringRule>)
- `Claim.java` and `AlertEvent.java` (from Task 2)
- `ClaimRepository`, `AlertRepository` (from Task 2)

---

### backend/src/main/java/com/fraudscan/consumer/ClaimEventConsumer.java

**Responsibilities:**
- Spring Kafka `@KafkaListener` on topic `claims.events`, consumer group `fraudscan-group`
- Deserialize JSON payload using Jackson `ObjectMapper` into a `Claim` DTO/entity
- Persist the `Claim` via `ClaimRepository.save()` before scoring
- Delegate to `ScoringEngine.score(claim)`
- Log the resulting alert severity for observability

**Public Interface:**
```java
package com.fraudscan.consumer;

@Component
public class ClaimEventConsumer {
    public ClaimEventConsumer(ObjectMapper objectMapper,
                               ClaimRepository claimRepository,
                               ScoringEngine scoringEngine) { ... }

    @KafkaListener(topics = "claims.events", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String message) { ... }
}
```

**Dependencies:**
- `ScoringEngine` (this task)
- `ClaimRepository` (from Task 2)
- `Claim.java` (from Task 2)
- Jackson `ObjectMapper` (Spring Boot auto-configured)

## Dependency Contracts (Read-Only)

### From task-2: Claim.java

```java
public class Claim {
    UUID getId();
    String getVin();
    BigDecimal getRepairCost();
    Integer getDaysSinceLoss();
    Instant getCreatedAt();
    void setVin(String vin);
    void setRepairCost(BigDecimal repairCost);
    void setDaysSinceLoss(Integer daysSinceLoss);
}
```

### From task-2: AlertEvent.java

```java
public class AlertEvent {
    UUID getId();
    Claim getClaim();
    AlertEvent.Severity getSeverity();
    Integer getCompositeScore();
    AlertEvent.AlertStatus getStatus();
    Instant getCreatedAt();
    Instant getResolvedAt();
    enum Severity { LOW, MEDIUM, HIGH }
    enum AlertStatus { OPEN, RESOLVED }
}
```

### From task-2: ClaimRepository

```java
public interface ClaimRepository extends JpaRepository<Claim, UUID> {
    List<Claim> findDuplicateVinClaims(String vin, UUID excludeId, Instant since);
}
```

### From task-2: AlertRepository

```java
public interface AlertRepository extends JpaRepository<AlertEvent, UUID> {
    Page<AlertEvent> findBySeverityOrderByCreatedAtDesc(AlertEvent.Severity severity, Pageable pageable);
}
```

## Test Expectations

### Unit Tests

- [ ] `test_duplicate_vin_rule_returns_40_when_duplicate_found`: Mock `ClaimRepository.findDuplicateVinClaims` to return one claim; assert `DuplicateVinRule.evaluate(claim)` returns 40
- [ ] `test_duplicate_vin_rule_returns_0_when_no_duplicate`: Mock repository to return empty list; assert returns 0
- [ ] `test_high_repair_cost_rule_returns_30_above_threshold`: Create claim with `repairCost=15000`, threshold=10000; assert returns 30
- [ ] `test_high_repair_cost_rule_returns_0_below_threshold`: Create claim with `repairCost=5000`; assert returns 0
- [ ] `test_high_repair_cost_rule_returns_0_at_threshold`: `repairCost=10000` (not exceeding); assert returns 0
- [ ] `test_short_time_to_claim_rule_returns_30_at_threshold`: `daysSinceLoss=3`, threshold=3; assert returns 30
- [ ] `test_short_time_to_claim_rule_returns_30_below_threshold`: `daysSinceLoss=1`; assert returns 30
- [ ] `test_short_time_to_claim_rule_returns_0_above_threshold`: `daysSinceLoss=5`; assert returns 0
- [ ] `test_scoring_engine_sums_all_rules`: Mock rules returning [40, 30, 30]; assert compositeScore=100, severity=HIGH
- [ ] `test_scoring_engine_maps_low_severity`: compositeScore=20 → severity=LOW
- [ ] `test_scoring_engine_maps_medium_severity`: compositeScore=45 → severity=MEDIUM
- [ ] `test_scoring_engine_maps_high_severity`: compositeScore=70 → severity=HIGH
- [ ] `test_scoring_engine_persists_alert_event`: After `score()`, verify `AlertRepository.save()` was called with non-null AlertEvent
- [ ] `test_scoring_engine_returns_alert_event`: `score()` returns the persisted `AlertEvent` (non-null id, correct severity)
- [ ] `test_consumer_deserializes_and_scores`: Feed valid JSON `{"vin":"VIN1","repairCost":12000,"daysSinceLoss":1}` to `consume()`; verify `ClaimRepository.save()` and `ScoringEngine.score()` are called

### Test Data Requirements
- Mock `Claim`: `vin="1HGBH41JXMN109186"`, `repairCost=BigDecimal("12000")`, `daysSinceLoss=1`
- Mock `AlertEvent`: id=UUID, severity=HIGH, compositeScore=100, status=OPEN
- Kafka consumer tests use `@KafkaListenerTest` or mock the `consume()` method directly (no embedded Kafka required for unit tests)

### Mocking Requirements
- `ClaimRepository` — mock for DuplicateVinRule and consumer tests
- `AlertRepository` — mock for ScoringEngine tests; stub `save()` to return argument with generated id
- `ScoringRule` implementations — mock with fixed return values in ScoringEngine tests
- Do NOT require a live Kafka broker for unit tests; test `consume()` by calling it directly with a JSON string
