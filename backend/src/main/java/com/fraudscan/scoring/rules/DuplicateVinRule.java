package com.fraudscan.scoring.rules;

import com.fraudscan.model.Claim;
import com.fraudscan.repository.ClaimRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class DuplicateVinRule implements ScoringRule {

    private final ClaimRepository claimRepository;
    private final int windowDays;

    public DuplicateVinRule(ClaimRepository claimRepository,
                             @Value("${scoring.duplicate-vin-window-days:30}") int windowDays) {
        this.claimRepository = claimRepository;
        this.windowDays = windowDays;
    }

    @Override
    public int evaluate(Claim claim) {
        Instant since = Instant.now().minusSeconds((long) windowDays * 24 * 60 * 60);
        List<Claim> duplicates = claimRepository.findDuplicateVinClaims(
            claim.getVin(),
            claim.getId(),
            since
        );
        return duplicates.isEmpty() ? 0 : 40;
    }

    @Override
    public String getRuleName() {
        return "DUPLICATE_VIN";
    }
}
