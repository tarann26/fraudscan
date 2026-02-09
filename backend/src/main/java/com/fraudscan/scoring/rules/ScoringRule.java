package com.fraudscan.scoring.rules;

import com.fraudscan.model.Claim;

public interface ScoringRule {

    /**
     * Evaluate the claim and return a partial risk score (0–100).
     * 0 = no risk contribution from this rule.
     */
    int evaluate(Claim claim);

    /**
     * Human-readable rule name used in score_breakdowns.
     */
    String getRuleName();
}
