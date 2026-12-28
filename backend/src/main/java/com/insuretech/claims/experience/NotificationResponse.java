package com.insuretech.claims.experience;

import com.insuretech.claims.data.Notification;
import com.insuretech.claims.enums.NotificationChannel;
import com.insuretech.claims.enums.NotificationState;
import java.time.Instant;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record NotificationResponse(UUID id, String status, NotificationChannel channel, NotificationState state,
                                   int attempts, String lastError, Instant createdAt, Instant sentAt) {
    public static NotificationResponse of(Notification n) {
        return new NotificationResponse(n.getId(), n.getStatus(), n.getChannel(), n.getState(), n.getAttempts(),
                n.getLastError(), n.getCreatedAt(), n.getSentAt());
    }
}
