package com.insuretech.claims.experience;

import com.insuretech.claims.enums.ClaimStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ClaimDetailResponse(String id, String customerName, ClaimStatus status, Instant updatedAt,
                                  long version, UUID trackingToken, List<TransitionResponse> allowedTransitions,
                                  List<HistoryResponse> history, List<NotificationResponse> notifications) {
}
