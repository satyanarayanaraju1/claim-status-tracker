package com.insuretech.claims.experience;

import com.insuretech.claims.enums.ClaimStatus;

public record TransitionResponse(ClaimStatus toStatus, boolean noteRequired, boolean notifiesCustomer) {
}
