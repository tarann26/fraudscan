package com.fraudscan.api;

import com.fraudscan.model.AlertEvent;
import com.fraudscan.model.Claim;
import com.fraudscan.repository.AlertRepository;
import com.fraudscan.repository.ClaimRepository;
import com.fraudscan.scoring.ScoringEngine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class AlertController {

    private static final int PAGE_SIZE = 20;

    private final ClaimRepository claimRepository;
    private final AlertRepository alertRepository;
    private final ScoringEngine scoringEngine;

    public AlertController(ClaimRepository claimRepository,
                           AlertRepository alertRepository,
                           ScoringEngine scoringEngine) {
        this.claimRepository = claimRepository;
        this.alertRepository = alertRepository;
        this.scoringEngine = scoringEngine;
    }

    /** POST /api/claims */
    @PostMapping("/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public AlertEvent ingestClaim(@RequestBody ClaimRequest request) {
        validateClaimRequest(request);

        Claim claim = new Claim();
        claim.setVin(request.getVin());
        claim.setRepairCost(request.getRepairCost());
        claim.setDaysSinceLoss(request.getDaysSinceLoss());
        claim.setCreatedAt(Instant.now());

        Claim savedClaim = claimRepository.save(claim);
        return scoringEngine.score(savedClaim);
    }

    /** GET /api/alerts?severity=HIGH&page=0 */
    @GetMapping("/alerts")
    public Page<AlertEvent> getAlerts(
            @RequestParam(required = false) String severity,
            @RequestParam(defaultValue = "0") int page) {

        Pageable pageable = PageRequest.of(page, PAGE_SIZE);

        if (severity != null) {
            AlertEvent.Severity severityEnum;
            try {
                severityEnum = AlertEvent.Severity.valueOf(severity);
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid severity: " + severity);
            }
            return alertRepository.findBySeverityOrderByCreatedAtDesc(severityEnum, pageable);
        }

        return alertRepository.findAll(pageable);
    }

    /** PATCH /api/alerts/{id}/resolve */
    @PatchMapping("/alerts/{id}/resolve")
    public ResponseEntity<AlertEvent> resolveAlert(@PathVariable UUID id) {
        return alertRepository.findById(id)
                .map(alert -> {
                    alert.setStatus(AlertEvent.AlertStatus.RESOLVED);
                    alert.setResolvedAt(Instant.now());
                    AlertEvent saved = alertRepository.save(alert);
                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private void validateClaimRequest(ClaimRequest request) {
        if (request.getVin() == null || request.getVin().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "vin must not be blank");
        }
        if (request.getRepairCost() == null || request.getRepairCost().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "repairCost must be positive");
        }
        if (request.getDaysSinceLoss() == null || request.getDaysSinceLoss() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "daysSinceLoss must be >= 0");
        }
    }
}
