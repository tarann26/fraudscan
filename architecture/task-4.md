# Task 4: REST Alert API & Backend Tests

## System Overview

Task 4 exposes the fraud detection data through three REST endpoints managed by `AlertController`. It also delivers the complete backend test suite: unit tests for the scoring engine (mocking all dependencies) and Spring MVC integration tests for the controller. This task depends on all previous backend tasks and is the final backend deliverable before the frontend can wire up real API calls.

## Files to Implement

### backend/src/main/java/com/fraudscan/api/AlertController.java

**Responsibilities:**
- `POST /api/claims` — accept a `ClaimRequest` JSON body, persist as `Claim`, run through `ScoringEngine`, return `AlertEvent` as JSON with HTTP 201
- `GET /api/alerts` — accept optional `severity` query param (LOW/MEDIUM/HIGH) and `page` param (default 0, page size 20), return paginated `Page<AlertEvent>` as JSON with HTTP 200
- `PATCH /api/alerts/{id}/resolve` — find alert by id, set status=RESOLVED and resolvedAt=now(), save and return updated `AlertEvent` as JSON with HTTP 200; return 404 if not found

**Public Interface:**
```java
package com.fraudscan.api;

@RestController
@RequestMapping("/api")
public class AlertController {

    public AlertController(ClaimRepository claimRepository,
                            AlertRepository alertRepository,
                            ScoringEngine scoringEngine) { ... }

    /** POST /api/claims */
    @PostMapping("/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public AlertEvent ingestClaim(@RequestBody @Valid ClaimRequest request) { ... }

    /** GET /api/alerts?severity=HIGH&page=0 */
    @GetMapping("/alerts")
    public Page<AlertEvent> getAlerts(
        @RequestParam(required = false) String severity,
        @RequestParam(defaultValue = "0") int page) { ... }

    /** PATCH /api/alerts/{id}/resolve */
    @PatchMapping("/alerts/{id}/resolve")
    public ResponseEntity<AlertEvent> resolveAlert(@PathVariable UUID id) { ... }
}
```

**Dependencies:**
- `ScoringEngine` (from Task 3)
- `ClaimRepository`, `AlertRepository` (from Task 2)
- `Claim.java`, `AlertEvent.java` (from Task 2)

---

### backend/src/main/java/com/fraudscan/api/ClaimRequest.java

**Responsibilities:**
- DTO for `POST /api/claims` request body
- Fields with Bean Validation annotations: `vin` (not blank, 17 chars max), `repairCost` (not null, positive), `daysSinceLoss` (not null, min 0)

**Public Interface:**
```java
package com.fraudscan.api;

public class ClaimRequest {
    @NotBlank
    @Size(max = 17)
    private String vin;

    @NotNull
    @Positive
    private BigDecimal repairCost;

    @NotNull
    @Min(0)
    private Integer daysSinceLoss;

    // getters and setters
}
```

**Dependencies:** None

---

### backend/src/test/java/com/fraudscan/scoring/ScoringEngineTest.java

**Responsibilities:**
- Pure unit tests for `ScoringEngine` with all dependencies mocked (Mockito)
- Cover all severity mappings (LOW, MEDIUM, HIGH) and edge cases

**Public Interface:**
```java
package com.fraudscan.scoring;

@ExtendWith(MockitoExtension.class)
class ScoringEngineTest {
    @Mock ClaimRepository claimRepository;
    @Mock AlertRepository alertRepository;
    @InjectMocks ScoringEngine scoringEngine;

    // test methods...
}
```

**Dependencies:**
- `ScoringEngine` (from Task 3)
- `DuplicateVinRule`, `HighRepairCostRule`, `ShortTimeToClaimRule` (from Task 3)
- Mockito

---

### backend/src/test/java/com/fraudscan/api/AlertControllerTest.java

**Responsibilities:**
- Spring MVC integration tests using `@WebMvcTest(AlertController.class)`
- Mock `ScoringEngine`, `ClaimRepository`, `AlertRepository` with `@MockBean`
- Verify HTTP status codes, response bodies, and error handling

**Public Interface:**
```java
package com.fraudscan.api;

@WebMvcTest(AlertController.class)
class AlertControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean ScoringEngine scoringEngine;
    @MockBean ClaimRepository claimRepository;
    @MockBean AlertRepository alertRepository;

    // test methods using mockMvc.perform(...)
}
```

**Dependencies:**
- `AlertController` (this task)
- `ScoringEngine` (from Task 3)
- `ClaimRepository`, `AlertRepository` (from Task 2)
- Spring Test + MockMvc

## Dependency Contracts (Read-Only)

### From task-3: ScoringEngine

```java
@Service
public class ScoringEngine {
    public AlertEvent score(Claim claim);
    public AlertEvent.Severity mapSeverity(int compositeScore);
}
```

### From task-2: AlertRepository

```java
public interface AlertRepository extends JpaRepository<AlertEvent, UUID> {
    Page<AlertEvent> findBySeverityOrderByCreatedAtDesc(AlertEvent.Severity severity, Pageable pageable);
    Page<AlertEvent> findByStatusOrderByCreatedAtDesc(AlertEvent.AlertStatus status, Pageable pageable);
}
```

### From task-2: ClaimRepository

```java
public interface ClaimRepository extends JpaRepository<Claim, UUID> {
    Claim save(Claim claim);
}
```

### From task-2: AlertEvent.java

```java
public class AlertEvent {
    UUID getId();
    Claim getClaim();
    AlertEvent.Severity getSeverity();      // LOW | MEDIUM | HIGH
    Integer getCompositeScore();
    AlertEvent.AlertStatus getStatus();     // OPEN | RESOLVED
    Instant getCreatedAt();
    Instant getResolvedAt();
    void setStatus(AlertEvent.AlertStatus status);
    void setResolvedAt(Instant resolvedAt);
}
```

## Test Expectations

### Unit Tests — ScoringEngineTest

- [ ] `test_score_all_rules_fire_returns_high`: All three rules contribute max scores (40+30+30=100); assert severity=HIGH, compositeScore=100
- [ ] `test_score_no_rules_fire_returns_low`: All rules return 0; assert severity=LOW, compositeScore=0
- [ ] `test_score_medium_band`: Rules return scores summing to 45; assert severity=MEDIUM
- [ ] `test_score_boundary_30_is_medium`: compositeScore=30 → MEDIUM (not LOW)
- [ ] `test_score_boundary_60_is_high`: compositeScore=60 → HIGH (not MEDIUM)
- [ ] `test_score_persists_alert_event`: Verify `AlertRepository.save()` called once with an `AlertEvent` having correct severity and status=OPEN
- [ ] `test_score_returns_persisted_alert`: Return value of `score()` is the `AlertEvent` returned by `AlertRepository.save()`

### Integration Tests — AlertControllerTest

- [ ] `test_post_claims_returns_201`: `POST /api/claims` with valid body `{"vin":"VIN1","repairCost":12000,"daysSinceLoss":1}` returns 201 and JSON AlertEvent
- [ ] `test_post_claims_invalid_vin_returns_400`: `POST /api/claims` with empty vin returns 400
- [ ] `test_post_claims_negative_repair_cost_returns_400`: `POST /api/claims` with `repairCost=-100` returns 400
- [ ] `test_get_alerts_no_filter_returns_200`: `GET /api/alerts` returns 200 and JSON page object
- [ ] `test_get_alerts_severity_high_filters`: `GET /api/alerts?severity=HIGH` calls `findBySeverityOrderByCreatedAtDesc` with `Severity.HIGH`
- [ ] `test_get_alerts_invalid_severity_returns_400`: `GET /api/alerts?severity=INVALID` returns 400
- [ ] `test_patch_resolve_returns_200`: `PATCH /api/alerts/{id}/resolve` for existing alert returns 200 with status=RESOLVED and non-null resolvedAt
- [ ] `test_patch_resolve_not_found_returns_404`: `PATCH /api/alerts/{nonexistent-id}/resolve` returns 404

### Test Data Requirements
- Mock `AlertEvent`: `id=UUID.fromString("00000000-0000-0000-0000-000000000001")`, severity=HIGH, compositeScore=100, status=OPEN
- Mock `Page<AlertEvent>`: `new PageImpl<>(List.of(mockAlert))`
- Valid `ClaimRequest` JSON: `{"vin":"1HGBH41JXMN109186","repairCost":12000,"daysSinceLoss":1}`

### Mocking Requirements
- `ScoringEngine.score()` — stub to return mock AlertEvent with severity=HIGH
- `ClaimRepository.save()` — stub to return claim with generated id
- `AlertRepository.save()` — stub to return AlertEvent with status=RESOLVED and resolvedAt set
- `AlertRepository.findBySeverityOrderByCreatedAtDesc()` — stub to return PageImpl with one alert
- `AlertRepository.findById()` — stub to return Optional.of(mockAlert) or Optional.empty() for 404 test
