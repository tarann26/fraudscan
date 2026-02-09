package com.fraudscan.scoring.rules;

import com.fraudscan.model.Claim;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ShortTimeToClaimRule implements ScoringRule {

    private final int thresholdDays;

    public ShortTimeToClaimRule(@Value("${scoring.time-to-claim-days:3}") int thresholdDays) {
        this.thresholdDays = thresholdDays;
    }

    @Override
    public int evaluate(Claim claim) {
        if (claim.getDaysSinceLoss() != null && claim.getDaysSinceLoss() <= thresholdDays) {
            return 30;
        }
        return 0;
    }

    @Override
    public String getRuleName() {
        return "SHORT_TIME_TO_CLAIM";
    }
}
