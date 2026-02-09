package com.fraudscan.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fraudscan.model.AlertEvent;
import com.fraudscan.model.Claim;
import com.fraudscan.repository.ClaimRepository;
import com.fraudscan.scoring.ScoringEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ClaimEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ClaimEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final ClaimRepository claimRepository;
    private final ScoringEngine scoringEngine;

    public ClaimEventConsumer(ObjectMapper objectMapper,
                               ClaimRepository claimRepository,
                               ScoringEngine scoringEngine) {
        this.objectMapper = objectMapper;
        this.claimRepository = claimRepository;
        this.scoringEngine = scoringEngine;
    }

    @KafkaListener(topics = "claims.events", groupId = "${spring.kafka.consumer.group-id:fraudscan-group}")
    public void consume(String message) {
        try {
            Claim claim = objectMapper.readValue(message, Claim.class);
            Claim saved = claimRepository.save(claim);
            AlertEvent alert = scoringEngine.score(saved);
            log.info("Processed claim {}: severity={}", saved.getId(), alert.getSeverity());
        } catch (Exception e) {
            log.error("Failed to process claim event: {}", e.getMessage(), e);
        }
    }
}
