package com.insuretech.claims.web;

import com.insuretech.claims.claim.*;
import com.insuretech.claims.notification.Notification;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Response shapes from docs/openapi.yaml. Entities are never serialised directly. */
final class Views {
    private Views() {
    }

    record AdjusterView(String id, String name) {
    }

    record Summary(String id, String customerName, ClaimStatus status, Instant updatedAt) {
        static Summary of(Claim c) {
            return new Summary(c.getId(), c.getCustomerName(), c.getStatus(), c.getUpdatedAt());
        }
    }

    record Transition(ClaimStatus toStatus, boolean noteRequired, boolean notifiesCustomer) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record HistoryView(ClaimStatus fromStatus, ClaimStatus toStatus, String note, String changedBy,
                       Instant changedAt) {
        static HistoryView of(StatusHistory h) {
            return new HistoryView(h.getFromStatus(), h.getToStatus(), h.getNote(), h.getChangedBy(),
                    h.getChangedAt());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record NotificationView(UUID id, String status, Notification.Channel channel, Notification.State state,
                            int attempts, String lastError, Instant createdAt, Instant sentAt) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getId(), n.getStatus(), n.getChannel(), n.getState(), n.getAttempts(),
                    n.getLastError(), n.getCreatedAt(), n.getSentAt());
        }
    }

    record Detail(String id, String customerName, ClaimStatus status, Instant updatedAt, long version,
                  UUID trackingToken, List<Transition> allowedTransitions, List<HistoryView> history,
                  List<NotificationView> notifications) {
    }

    record Step(ClaimStatus status, String label, Instant at) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Tracking(String claimId, ClaimStatus status, String headline, String nextStep, String customerNote,
                    Instant updatedAt, List<Step> timeline) {
    }
}
