package com.insuretech.claims.notification;

import com.insuretech.claims.notification.Notification.Channel;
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
    public record Request(String claimId, Long historyId, String status, String email, String phone,
                          Map<String, String> payload) {
    }

    private final NotificationRepository repository;
    private final JsonMapper json;

    NotificationRequests(NotificationRepository repository, JsonMapper json) {
        this.repository = repository;
        this.json = json;
    }

    /** Must run inside the caller's transaction, so the rows are atomic with the change. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Request request) {
        boolean hasEmail = hasText(request.email());
        boolean hasPhone = hasText(request.phone());
        if (hasEmail) {
            save(request, Channel.EMAIL, request.email());
        }
        if (hasPhone) {
            save(request, Channel.SMS, request.phone());
        }
        if (!hasEmail && !hasPhone) {
            save(request, null, null);
        }
    }

    private void save(Request r, Channel channel, String recipient) {
        repository.save(new Notification(r.claimId(), r.historyId(), r.status(), channel, recipient,
                json.writeValueAsString(r.payload()), MDC.get("correlationId"), Instant.now()));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
