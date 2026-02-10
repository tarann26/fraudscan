package com.fraudscan.api;

import com.fraudscan.model.AlertEvent;
import com.fraudscan.model.Claim;
import com.fraudscan.repository.AlertRepository;
import com.fraudscan.repository.ClaimRepository;
import com.fraudscan.scoring.ScoringEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = AlertController.class,
        excludeAutoConfiguration = KafkaAutoConfiguration.class)
class AlertControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    ScoringEngine scoringEngine;

    @MockBean
    ClaimRepository claimRepository;

    @MockBean
    AlertRepository alertRepository;

    private AlertEvent mockAlert;
    private final UUID alertId = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        mockAlert = new AlertEvent();
        mockAlert.setId(alertId);
        mockAlert.setSeverity(AlertEvent.Severity.HIGH);
        mockAlert.setCompositeScore(100);
        mockAlert.setStatus(AlertEvent.AlertStatus.OPEN);
        mockAlert.setCreatedAt(Instant.now());

        Claim claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setVin("1HGBH41JXMN109186");
        claim.setRepairCost(new BigDecimal("12000"));
        claim.setDaysSinceLoss(1);
        claim.setCreatedAt(Instant.now());

        when(claimRepository.save(any(Claim.class))).thenReturn(claim);
        when(scoringEngine.score(any(Claim.class))).thenReturn(mockAlert);

        Page<AlertEvent> mockPage = new PageImpl<>(List.of(mockAlert), PageRequest.of(0, 20), 1);
        when(alertRepository.findBySeverityOrderByCreatedAtDesc(any(AlertEvent.Severity.class), any(Pageable.class)))
                .thenReturn(mockPage);
        when(alertRepository.findAll(any(Pageable.class))).thenReturn(mockPage);

        when(alertRepository.findById(alertId)).thenReturn(Optional.of(mockAlert));

        AlertEvent resolvedAlert = new AlertEvent();
        resolvedAlert.setId(alertId);
        resolvedAlert.setSeverity(AlertEvent.Severity.HIGH);
        resolvedAlert.setCompositeScore(100);
        resolvedAlert.setStatus(AlertEvent.AlertStatus.RESOLVED);
        resolvedAlert.setCreatedAt(mockAlert.getCreatedAt());
        resolvedAlert.setResolvedAt(Instant.now());
        when(alertRepository.save(any(AlertEvent.class))).thenReturn(resolvedAlert);
    }

    @Test
    void test_post_claims_returns_201() throws Exception {
        mockMvc.perform(post("/api/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vin\":\"1HGBH41JXMN109186\",\"repairCost\":12000,\"daysSinceLoss\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.severity").value("HIGH"));
    }

    @Test
    void test_post_claims_invalid_vin_returns_400() throws Exception {
        mockMvc.perform(post("/api/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vin\":\"\",\"repairCost\":12000,\"daysSinceLoss\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void test_post_claims_negative_repair_cost_returns_400() throws Exception {
        mockMvc.perform(post("/api/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vin\":\"VIN1\",\"repairCost\":-100,\"daysSinceLoss\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void test_get_alerts_no_filter_returns_200() throws Exception {
        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void test_get_alerts_severity_high_filters() throws Exception {
        mockMvc.perform(get("/api/alerts").param("severity", "HIGH"))
                .andExpect(status().isOk());

        verify(alertRepository).findBySeverityOrderByCreatedAtDesc(
                eq(AlertEvent.Severity.HIGH), any(Pageable.class));
    }

    @Test
    void test_get_alerts_invalid_severity_returns_400() throws Exception {
        mockMvc.perform(get("/api/alerts").param("severity", "INVALID"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void test_patch_resolve_returns_200() throws Exception {
        mockMvc.perform(patch("/api/alerts/{id}/resolve", alertId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedAt").isNotEmpty());
    }

    @Test
    void test_patch_resolve_not_found_returns_404() throws Exception {
        UUID nonExistentId = UUID.fromString("00000000-0000-0000-0000-000000000099");
        when(alertRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/alerts/{id}/resolve", nonExistentId))
                .andExpect(status().isNotFound());
    }
}
