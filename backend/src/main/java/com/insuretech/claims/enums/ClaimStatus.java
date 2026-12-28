package com.insuretech.claims.enums;

import java.util.List;

/** The lifecycle from Appendix A. The only place transition rules are defined. */
public enum ClaimStatus {
    LODGED, UNDER_ASSESSMENT, AWAITING_DOCUMENTS, APPROVED, REPAIR_IN_PROGRESS, SETTLED, REJECTED;

    public List<ClaimStatus> allowedNext() {
        return switch (this) {
            case LODGED -> List.of(UNDER_ASSESSMENT, REJECTED);
            case UNDER_ASSESSMENT -> List.of(AWAITING_DOCUMENTS, APPROVED, REJECTED);
            case AWAITING_DOCUMENTS -> List.of(UNDER_ASSESSMENT);
            case APPROVED -> List.of(REPAIR_IN_PROGRESS, SETTLED);
            case REPAIR_IN_PROGRESS -> List.of(SETTLED);
            case SETTLED, REJECTED -> List.of();
        };
    }

    public boolean notifiesCustomer() {
        return this != UNDER_ASSESSMENT;
    }

    /** True when a note is mandatory. Such a note is also shown to the customer. */
    public boolean requiresNote() {
        return this == REJECTED || this == AWAITING_DOCUMENTS;
    }
}
