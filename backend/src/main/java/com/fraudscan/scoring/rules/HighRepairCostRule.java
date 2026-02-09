package com.fraudscan.scoring.rules;

import com.fraudscan.model.Claim;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class HighRepairCostRule implements ScoringRule {

    private final BigDecimal threshold;

    public HighRepairCostRule(@Value("${scoring.repair-cost-threshold:10000}") BigDecimal threshold) {
        this.threshold = threshold;
    }

    @Override
    public int evaluate(Claim claim) {
        if (claim.getRepairCost() != null && claim.getRepairCost().compareTo(threshold) > 0) {
            return 30;
        }
        return 0;
    }

    @Override
    public String getRuleName() {
        return "HIGH_REPAIR_COST";
    }
}
