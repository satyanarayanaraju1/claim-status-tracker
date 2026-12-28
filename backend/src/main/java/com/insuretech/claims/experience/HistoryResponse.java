package com.insuretech.claims.experience;

import com.insuretech.claims.data.StatusHistory;
import com.insuretech.claims.enums.ClaimStatus;
import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HistoryResponse(ClaimStatus fromStatus, ClaimStatus toStatus, String note, String changedBy,
                              Instant changedAt) {
    public static HistoryResponse of(StatusHistory h) {
        return new HistoryResponse(h.getFromStatus(), h.getToStatus(), h.getNote(), h.getChangedBy(),
                h.getChangedAt());
    }
}
