package com.insuretech.workbench.enums;

import java.util.List;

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

    public boolean closed() {
        return this == SETTLED || this == REJECTED;
    }

    public boolean requiresNote() {
        return this == REJECTED || this == AWAITING_DOCUMENTS;
    }
}
