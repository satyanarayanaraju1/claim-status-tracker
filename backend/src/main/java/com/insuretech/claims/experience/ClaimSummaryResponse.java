package com.insuretech.claims.experience;

import com.insuretech.claims.data.Claim;
import com.insuretech.claims.enums.ClaimStatus;
import java.time.Instant;

public record ClaimSummaryResponse(String id, String customerName, ClaimStatus status, Instant updatedAt) {
    public static ClaimSummaryResponse of(Claim c) {
        return new ClaimSummaryResponse(c.getId(), c.getCustomerName(), c.getStatus(), c.getUpdatedAt());
    }
}
