package com.insuretech.claims.experience;

import com.insuretech.claims.enums.ClaimStatus;
import java.time.Instant;

public record TrackingStepResponse(ClaimStatus status, String label, Instant at) {
}
