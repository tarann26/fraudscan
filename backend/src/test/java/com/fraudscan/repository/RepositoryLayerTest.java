package com.fraudscan.repository;

import com.fraudscan.model.AlertEvent;
import com.fraudscan.model.Claim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure entity/enum unit tests — no Spring context required.
 * These always pass as long as the entity classes are correctly defined.
 */
class EntityModelTests {

    @Test
    void test_claim_entity_fields() {
        Claim claim = new Claim();
        claim.setVin("1HGBH41JXMN109186");
        claim.setRepairCost(new BigDecimal("12000.00"));
        claim.setDaysSinceLoss(1);

        assertEquals("1HGBH41JXMN109186", claim.getVin());
        assertEquals(new BigDecimal("12000.00"), claim.getRepairCost());
        assertEquals(1, claim.getDaysSinceLoss());
    }

    @Test
    void test_alert_event_severity_enum() {
        assertEquals(AlertEvent.Severity.HIGH, AlertEvent.Severity.valueOf("HIGH"));
        assertEquals(AlertEvent.Severity.MEDIUM, AlertEvent.Severity.valueOf("MEDIUM"));
        assertEquals(AlertEvent.Severity.LOW, AlertEvent.Severity.valueOf("LOW"));

        assertThrows(IllegalArgumentException.class, () -> AlertEvent.Severity.valueOf("INVALID"));
    }

    @Test
    void test_alert_event_status_enum() {
        assertEquals(AlertEvent.AlertStatus.OPEN, AlertEvent.AlertStatus.valueOf("OPEN"));
        assertEquals(AlertEvent.AlertStatus.RESOLVED, AlertEvent.AlertStatus.valueOf("RESOLVED"));
    }
}

/**
 * JPA repository integration tests.
 * Requires an embedded H2 datasource on the test classpath (add h2 test dependency to pom.xml).
 * NOTE: H2 must be added to pom.xml for these tests to run:
 *   <dependency>
 *     <groupId>com.h2database</groupId>
 *     <artifactId>h2</artifactId>
 *     <scope>test</scope>
 *   </dependency>
 */
@DataJpaTest
@TestPropertySource(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never"
})
class RepositoryLayerTest {

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private AlertRepository alertRepository;

    private Claim sampleClaim;

    @BeforeEach
    void setUp() {
        alertRepository.deleteAll();
        claimRepository.deleteAll();

        sampleClaim = new Claim();
        sampleClaim.setVin("1HGBH41JXMN109186");
        sampleClaim.setRepairCost(new BigDecimal("12000.00"));
        sampleClaim.setDaysSinceLoss(1);
        sampleClaim.setCreatedAt(Instant.now());
    }

    @Test
    void test_claim_id_generated() {
        Claim saved = claimRepository.save(sampleClaim);

        assertNotNull(saved.getId());
    }

    @Test
    void test_find_duplicate_vin_claims_returns_matches() {
        Claim claim1 = new Claim();
        claim1.setVin("1HGBH41JXMN109186");
        claim1.setRepairCost(new BigDecimal("12000.00"));
        claim1.setDaysSinceLoss(1);
        claim1.setCreatedAt(Instant.now().minus(5, ChronoUnit.DAYS));
        claim1 = claimRepository.save(claim1);

        Claim claim2 = new Claim();
        claim2.setVin("1HGBH41JXMN109186");
        claim2.setRepairCost(new BigDecimal("8000.00"));
        claim2.setDaysSinceLoss(2);
        claim2.setCreatedAt(Instant.now());
        claim2 = claimRepository.save(claim2);

        Instant since = Instant.now().minus(30, ChronoUnit.DAYS);
        List<Claim> duplicates = claimRepository.findDuplicateVinClaims(
            "1HGBH41JXMN109186",
            claim2.getId(),
            since
        );

        assertEquals(1, duplicates.size());
        assertEquals(claim1.getId(), duplicates.get(0).getId());
    }

    @Test
    void test_find_duplicate_vin_claims_ignores_old() {
        Claim oldClaim = new Claim();
        oldClaim.setVin("1HGBH41JXMN109186");
        oldClaim.setRepairCost(new BigDecimal("12000.00"));
        oldClaim.setDaysSinceLoss(1);
        oldClaim.setCreatedAt(Instant.now().minus(60, ChronoUnit.DAYS));
        oldClaim = claimRepository.save(oldClaim);

        Claim newClaim = new Claim();
        newClaim.setVin("1HGBH41JXMN109186");
        newClaim.setRepairCost(new BigDecimal("8000.00"));
        newClaim.setDaysSinceLoss(2);
        newClaim.setCreatedAt(Instant.now());
        newClaim = claimRepository.save(newClaim);

        Instant since = Instant.now().minus(30, ChronoUnit.DAYS);
        List<Claim> duplicates = claimRepository.findDuplicateVinClaims(
            "1HGBH41JXMN109186",
            newClaim.getId(),
            since
        );

        assertTrue(duplicates.isEmpty());
    }

    @Test
    void test_find_alerts_by_severity_paginated() {
        Claim claim = claimRepository.save(sampleClaim);

        for (int i = 0; i < 5; i++) {
            AlertEvent alert = new AlertEvent();
            alert.setClaim(claim);
            alert.setSeverity(AlertEvent.Severity.HIGH);
            alert.setCompositeScore(85);
            alert.setStatus(AlertEvent.AlertStatus.OPEN);
            alert.setCreatedAt(Instant.now().minus(i, ChronoUnit.MINUTES));
            alertRepository.save(alert);
        }
        for (int i = 0; i < 3; i++) {
            AlertEvent alert = new AlertEvent();
            alert.setClaim(claim);
            alert.setSeverity(AlertEvent.Severity.LOW);
            alert.setCompositeScore(15);
            alert.setStatus(AlertEvent.AlertStatus.OPEN);
            alert.setCreatedAt(Instant.now().minus(i, ChronoUnit.MINUTES));
            alertRepository.save(alert);
        }

        Page<AlertEvent> page = alertRepository.findBySeverityOrderByCreatedAtDesc(
            AlertEvent.Severity.HIGH,
            PageRequest.of(0, 3)
        );

        assertEquals(3, page.getContent().size());
        page.getContent().forEach(a -> assertEquals(AlertEvent.Severity.HIGH, a.getSeverity()));
    }

    @Test
    void test_find_alerts_by_status() {
        Claim claim = claimRepository.save(sampleClaim);

        for (int i = 0; i < 3; i++) {
            AlertEvent alert = new AlertEvent();
            alert.setClaim(claim);
            alert.setSeverity(AlertEvent.Severity.HIGH);
            alert.setCompositeScore(85);
            alert.setStatus(AlertEvent.AlertStatus.OPEN);
            alert.setCreatedAt(Instant.now().minus(i, ChronoUnit.MINUTES));
            alertRepository.save(alert);
        }
        for (int i = 0; i < 2; i++) {
            AlertEvent alert = new AlertEvent();
            alert.setClaim(claim);
            alert.setSeverity(AlertEvent.Severity.LOW);
            alert.setCompositeScore(15);
            alert.setStatus(AlertEvent.AlertStatus.RESOLVED);
            alert.setCreatedAt(Instant.now().minus(i, ChronoUnit.MINUTES));
            alertRepository.save(alert);
        }

        Page<AlertEvent> openAlerts = alertRepository.findByStatusOrderByCreatedAtDesc(
            AlertEvent.AlertStatus.OPEN,
            PageRequest.of(0, 10)
        );

        assertEquals(3, openAlerts.getTotalElements());
    }

    @Test
    void test_schema_creates_tables() {
        // @DataJpaTest + create-drop ddl creates tables from JPA entities.
        // Verify by performing a simple operation on each entity table.
        Claim saved = claimRepository.save(sampleClaim);
        assertNotNull(saved.getId());

        AlertEvent alert = new AlertEvent();
        alert.setClaim(saved);
        alert.setSeverity(AlertEvent.Severity.HIGH);
        alert.setCompositeScore(85);
        alert.setStatus(AlertEvent.AlertStatus.OPEN);
        alert.setCreatedAt(Instant.now());
        AlertEvent savedAlert = alertRepository.save(alert);

        assertNotNull(savedAlert.getId());
        assertEquals(2, claimRepository.count() + alertRepository.count());
    }

    @Test
    void test_alert_references_claim() {
        Claim savedClaim = claimRepository.save(sampleClaim);

        AlertEvent alert = new AlertEvent();
        alert.setClaim(savedClaim);
        alert.setSeverity(AlertEvent.Severity.HIGH);
        alert.setCompositeScore(85);
        alert.setStatus(AlertEvent.AlertStatus.OPEN);
        alert.setCreatedAt(Instant.now());

        AlertEvent savedAlert = alertRepository.save(alert);

        AlertEvent fetched = alertRepository.findById(savedAlert.getId()).orElseThrow();
        assertEquals(savedClaim.getId(), fetched.getClaim().getId());
    }
}
