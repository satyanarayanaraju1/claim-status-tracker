package com.insuretech.claims.claim;

import static com.insuretech.claims.claim.ClaimStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClaimStatusTest {
    @Test
    void matchesAppendixAForEveryPair() {
        Map<ClaimStatus, Set<ClaimStatus>> expected = Map.of(
                LODGED, Set.of(UNDER_ASSESSMENT, REJECTED),
                UNDER_ASSESSMENT, Set.of(AWAITING_DOCUMENTS, APPROVED, REJECTED),
                AWAITING_DOCUMENTS, Set.of(UNDER_ASSESSMENT),
                APPROVED, Set.of(REPAIR_IN_PROGRESS, SETTLED),
                REPAIR_IN_PROGRESS, Set.of(SETTLED),
                SETTLED, Set.of(),
                REJECTED, Set.of());
        for (ClaimStatus from : values()) {
            assertThat(from.allowedNext()).containsExactlyInAnyOrderElementsOf(expected.get(from));
        }
    }
}
