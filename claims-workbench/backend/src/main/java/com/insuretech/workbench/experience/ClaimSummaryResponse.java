package com.insuretech.workbench.experience;

import com.insuretech.workbench.data.Claim;
import com.insuretech.workbench.enums.ClaimStatus;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public record ClaimSummaryResponse(String id, String claimantName, String market, String line, ClaimStatus status,
                                   String currency, BigDecimal outstanding, LocalDate nextActionDue,
                                   boolean overdue, long daysOpen) {
    public static ClaimSummaryResponse of(Claim c) {
        LocalDate due = c.getNextActionDue();
        return new ClaimSummaryResponse(c.getId(), c.getClaimantName(), c.getMarket(), c.getLine(), c.getStatus(),
                c.getPolicy().getCurrency(), c.outstanding(), due, due != null && due.isBefore(LocalDate.now()),
                Duration.between(c.getLodgedAt(), Instant.now()).toDays());
    }
}
