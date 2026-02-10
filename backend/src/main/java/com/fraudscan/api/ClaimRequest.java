package com.fraudscan.api;

import java.math.BigDecimal;

public class ClaimRequest {

    // Validated manually in AlertController: not blank, max 17 chars
    private String vin;

    // Validated manually in AlertController: not null, positive
    private BigDecimal repairCost;

    // Validated manually in AlertController: not null, min 0
    private Integer daysSinceLoss;

    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }

    public BigDecimal getRepairCost() { return repairCost; }
    public void setRepairCost(BigDecimal repairCost) { this.repairCost = repairCost; }

    public Integer getDaysSinceLoss() { return daysSinceLoss; }
    public void setDaysSinceLoss(Integer daysSinceLoss) { this.daysSinceLoss = daysSinceLoss; }
}
