package com.insuretech.claims.handlers;

import com.insuretech.claims.data.Notification;
import com.insuretech.claims.enums.NotificationChannel;
import com.insuretech.claims.experience.NotificationRequest;
import com.insuretech.claims.repository.NotificationRepository;
import java.time.Instant;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** The module's entry point. It knows nothing about claim classes. */
@Component
public class NotificationRequests {
    private final NotificationRepository repository;
    private final JsonMapper json;

    NotificationRequests(NotificationRepository repository, JsonMapper json) {
        this.repository = repository;
        this.json = json;
    }

    /** Must run inside the caller's transaction, so the rows are atomic with the change. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(NotificationRequest request) {
        boolean hasEmail = hasText(request.email());
        boolean hasPhone = hasText(request.phone());
        if (hasEmail) {
            save(request, NotificationChannel.EMAIL, request.email());
        }
        if (hasPhone) {
            save(request, NotificationChannel.SMS, request.phone());
        }
        if (!hasEmail && !hasPhone) {
            save(request, null, null);
        }
    }

    private void save(NotificationRequest r, NotificationChannel channel, String recipient) {
        repository.save(new Notification(r.claimId(), r.historyId(), r.status(), channel, recipient,
                json.writeValueAsString(r.payload()), MDC.get("correlationId"), Instant.now()));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
