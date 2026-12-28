package com.insuretech.claims.experience;

import com.insuretech.claims.enums.ClaimStatus;
import java.time.Instant;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TrackingResponse(String claimId, ClaimStatus status, String headline, String nextStep,
                               String customerNote, Instant updatedAt, List<TrackingStepResponse> timeline) {
}
