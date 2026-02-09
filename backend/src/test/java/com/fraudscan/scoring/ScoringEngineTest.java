package com.fraudscan.scoring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fraudscan.consumer.ClaimEventConsumer;
import com.fraudscan.model.AlertEvent;
import com.fraudscan.model.Claim;
import com.fraudscan.repository.AlertRepository;
import com.fraudscan.repository.ClaimRepository;
import com.fraudscan.scoring.rules.DuplicateVinRule;
import com.fraudscan.scoring.rules.HighRepairCostRule;
import com.fraudscan.scoring.rules.ScoringRule;
import com.fraudscan.scoring.rules.ShortTimeToClaimRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoringEngineTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private AlertRepository alertRepository;

    private Claim testClaim;

    @BeforeEach
    void setUp() {
        testClaim = new Claim();
        testClaim.setId(UUID.randomUUID());
        testClaim.setVin("1HGBH41JXMN109186");
        testClaim.setRepairCost(new BigDecimal("12000"));
        testClaim.setDaysSinceLoss(1);
        testClaim.setCreatedAt(Instant.now());
    }

    // ========================
    // DuplicateVinRule tests
    // ========================

    @Test
    void test_duplicate_vin_rule_returns_40_when_duplicate_found() {
        Claim duplicate = new Claim();
        duplicate.setId(UUID.randomUUID());
        duplicate.setVin("1HGBH41JXMN109186");

        when(claimRepository.findDuplicateVinClaims(any(), any(), any()))
            .thenReturn(List.of(duplicate));

        DuplicateVinRule rule = new DuplicateVinRule(claimRepository, 30);
        int score = rule.evaluate(testClaim);

        assertEquals(40, score);
    }

    @Test
    void test_duplicate_vin_rule_returns_0_when_no_duplicate() {
        when(claimRepository.findDuplicateVinClaims(any(), any(), any()))
            .thenReturn(Collections.emptyList());

        DuplicateVinRule rule = new DuplicateVinRule(claimRepository, 30);
        int score = rule.evaluate(testClaim);

        assertEquals(0, score);
    }

    // ========================
    // HighRepairCostRule tests
    // ========================

    @Test
    void test_high_repair_cost_rule_returns_30_above_threshold() {
        Claim claim = new Claim();
        claim.setRepairCost(new BigDecimal("15000"));

        HighRepairCostRule rule = new HighRepairCostRule(new BigDecimal("10000"));
        int score = rule.evaluate(claim);

        assertEquals(30, score);
    }

    @Test
    void test_high_repair_cost_rule_returns_0_below_threshold() {
        Claim claim = new Claim();
        claim.setRepairCost(new BigDecimal("5000"));

        HighRepairCostRule rule = new HighRepairCostRule(new BigDecimal("10000"));
        int score = rule.evaluate(claim);

        assertEquals(0, score);
    }

    @Test
    void test_high_repair_cost_rule_returns_0_at_threshold() {
        Claim claim = new Claim();
        claim.setRepairCost(new BigDecimal("10000"));

        HighRepairCostRule rule = new HighRepairCostRule(new BigDecimal("10000"));
        int score = rule.evaluate(claim);

        assertEquals(0, score);
    }

    // ========================
    // ShortTimeToClaimRule tests
    // ========================

    @Test
    void test_short_time_to_claim_rule_returns_30_at_threshold() {
        Claim claim = new Claim();
        claim.setDaysSinceLoss(3);

        ShortTimeToClaimRule rule = new ShortTimeToClaimRule(3);
        int score = rule.evaluate(claim);

        assertEquals(30, score);
    }

    @Test
    void test_short_time_to_claim_rule_returns_30_below_threshold() {
        Claim claim = new Claim();
        claim.setDaysSinceLoss(1);

        ShortTimeToClaimRule rule = new ShortTimeToClaimRule(3);
        int score = rule.evaluate(claim);

        assertEquals(30, score);
    }

    @Test
    void test_short_time_to_claim_rule_returns_0_above_threshold() {
        Claim claim = new Claim();
        claim.setDaysSinceLoss(5);

        ShortTimeToClaimRule rule = new ShortTimeToClaimRule(3);
        int score = rule.evaluate(claim);

        assertEquals(0, score);
    }

    // ========================
    // ScoringEngine tests
    // ========================

    @Test
    void test_scoring_engine_sums_all_rules() {
        ScoringRule rule1 = mock(ScoringRule.class);
        ScoringRule rule2 = mock(ScoringRule.class);
        ScoringRule rule3 = mock(ScoringRule.class);
        when(rule1.evaluate(any())).thenReturn(40);
        when(rule2.evaluate(any())).thenReturn(30);
        when(rule3.evaluate(any())).thenReturn(30);

        AlertEvent savedAlert = new AlertEvent();
        savedAlert.setId(UUID.randomUUID());
        savedAlert.setSeverity(AlertEvent.Severity.HIGH);
        savedAlert.setCompositeScore(100);
        savedAlert.setStatus(AlertEvent.AlertStatus.OPEN);
        when(alertRepository.save(any())).thenReturn(savedAlert);

        ScoringEngine engine = new ScoringEngine(Arrays.asList(rule1, rule2, rule3), claimRepository, alertRepository);
        AlertEvent result = engine.score(testClaim);

        assertEquals(AlertEvent.Severity.HIGH, result.getSeverity());
        assertEquals(100, result.getCompositeScore());
    }

    @Test
    void test_scoring_engine_maps_low_severity() {
        ScoringEngine engine = new ScoringEngine(Collections.emptyList(), claimRepository, alertRepository);
        AlertEvent.Severity severity = engine.mapSeverity(20);
        assertEquals(AlertEvent.Severity.LOW, severity);
    }

    @Test
    void test_scoring_engine_maps_medium_severity() {
        ScoringEngine engine = new ScoringEngine(Collections.emptyList(), claimRepository, alertRepository);
        AlertEvent.Severity severity = engine.mapSeverity(45);
        assertEquals(AlertEvent.Severity.MEDIUM, severity);
    }

    @Test
    void test_scoring_engine_maps_high_severity() {
        ScoringEngine engine = new ScoringEngine(Collections.emptyList(), claimRepository, alertRepository);
        AlertEvent.Severity severity = engine.mapSeverity(70);
        assertEquals(AlertEvent.Severity.HIGH, severity);
    }

    @Test
    void test_scoring_engine_persists_alert_event() {
        ScoringRule rule = mock(ScoringRule.class);
        when(rule.evaluate(any())).thenReturn(40);

        AlertEvent savedAlert = new AlertEvent();
        savedAlert.setId(UUID.randomUUID());
        savedAlert.setSeverity(AlertEvent.Severity.MEDIUM);
        savedAlert.setCompositeScore(40);
        savedAlert.setStatus(AlertEvent.AlertStatus.OPEN);
        when(alertRepository.save(any())).thenReturn(savedAlert);

        ScoringEngine engine = new ScoringEngine(List.of(rule), claimRepository, alertRepository);
        engine.score(testClaim);

        ArgumentCaptor<AlertEvent> captor = ArgumentCaptor.forClass(AlertEvent.class);
        verify(alertRepository).save(captor.capture());
        assertNotNull(captor.getValue());
        assertEquals(testClaim, captor.getValue().getClaim());
    }

    @Test
    void test_scoring_engine_returns_alert_event() {
        ScoringRule rule = mock(ScoringRule.class);
        when(rule.evaluate(any())).thenReturn(70);

        UUID alertId = UUID.randomUUID();
        AlertEvent savedAlert = new AlertEvent();
        savedAlert.setId(alertId);
        savedAlert.setSeverity(AlertEvent.Severity.HIGH);
        savedAlert.setCompositeScore(70);
        savedAlert.setStatus(AlertEvent.AlertStatus.OPEN);
        when(alertRepository.save(any())).thenReturn(savedAlert);

        ScoringEngine engine = new ScoringEngine(List.of(rule), claimRepository, alertRepository);
        AlertEvent result = engine.score(testClaim);

        assertNotNull(result);
        assertNotNull(result.getId());
        assertEquals(AlertEvent.Severity.HIGH, result.getSeverity());
    }

    // ========================
    // ClaimEventConsumer tests
    // ========================

    @Test
    void test_consumer_deserializes_and_scores() throws Exception {
        String json = "{\"vin\":\"VIN1\",\"repairCost\":12000,\"daysSinceLoss\":1}";

        Claim savedClaim = new Claim();
        savedClaim.setId(UUID.randomUUID());
        savedClaim.setVin("VIN1");
        savedClaim.setRepairCost(new BigDecimal("12000"));
        savedClaim.setDaysSinceLoss(1);

        when(claimRepository.save(any(Claim.class))).thenReturn(savedClaim);

        ScoringEngine scoringEngine = mock(ScoringEngine.class);
        AlertEvent mockAlert = new AlertEvent();
        mockAlert.setId(UUID.randomUUID());
        mockAlert.setSeverity(AlertEvent.Severity.HIGH);
        when(scoringEngine.score(any())).thenReturn(mockAlert);

        ObjectMapper objectMapper = new ObjectMapper();
        ClaimEventConsumer consumer = new ClaimEventConsumer(objectMapper, claimRepository, scoringEngine);
        consumer.consume(json);

        verify(claimRepository).save(any(Claim.class));
        verify(scoringEngine).score(savedClaim);
    }
}
