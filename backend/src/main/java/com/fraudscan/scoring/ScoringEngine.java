package com.fraudscan.scoring;

import com.fraudscan.model.AlertEvent;
import com.fraudscan.model.Claim;
import com.fraudscan.repository.AlertRepository;
import com.fraudscan.repository.ClaimRepository;
import com.fraudscan.scoring.rules.ScoringRule;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class ScoringEngine {

    private final List<ScoringRule> rules;
    private final ClaimRepository claimRepository;
    private final AlertRepository alertRepository;

    public ScoringEngine(List<ScoringRule> rules,
                          ClaimRepository claimRepository,
                          AlertRepository alertRepository) {
        this.rules = rules;
        this.claimRepository = claimRepository;
        this.alertRepository = alertRepository;
    }

    /**
     * Score the given claim, persist the AlertEvent, and return it.
     * Claim must already be persisted (has a non-null id).
     */
    public AlertEvent score(Claim claim) {
        int compositeScore = 0;
        for (ScoringRule rule : rules) {
            compositeScore += rule.evaluate(claim);
        }

        AlertEvent.Severity severity = mapSeverity(compositeScore);

        AlertEvent alert = new AlertEvent();
        alert.setClaim(claim);
        alert.setSeverity(severity);
        alert.setCompositeScore(compositeScore);
        alert.setStatus(AlertEvent.AlertStatus.OPEN);
        alert.setCreatedAt(Instant.now());

        return alertRepository.save(alert);
    }

    /**
     * Map a composite score integer to a Severity enum value.
     */
    public AlertEvent.Severity mapSeverity(int compositeScore) {
        if (compositeScore >= 60) {
            return AlertEvent.Severity.HIGH;
        } else if (compositeScore >= 30) {
            return AlertEvent.Severity.MEDIUM;
        } else {
            return AlertEvent.Severity.LOW;
        }
    }
}
