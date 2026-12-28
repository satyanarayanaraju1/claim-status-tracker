package com.insuretech.claims.data;

import com.insuretech.claims.enums.NotificationChannel;
import com.insuretech.claims.enums.NotificationState;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Outbox row. The id is also the vendor idempotency key. */
@Entity
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String claimId;
    private Long historyId;
    private String status;
    @Enumerated(EnumType.STRING)
    private NotificationChannel channel;
    private String recipient;
    private String template;
    private String payload;
    @Enumerated(EnumType.STRING)
    private NotificationState state;
    private int attempts;
    private Instant nextAttemptAt;
    private String lastError;
    private String vendorMessageId;
    private String correlationId;
    private Instant createdAt;
    private Instant sentAt;

    protected Notification() {
    }

    public Notification(String claimId, Long historyId, String status, NotificationChannel channel, String recipient,
                 String payload, String correlationId, Instant now) {
        this.claimId = claimId;
        this.historyId = historyId;
        this.status = status;
        this.channel = channel;
        this.recipient = recipient;
        this.template = "claim-status-" + status.toLowerCase();
        this.payload = payload;
        this.correlationId = correlationId;
        this.createdAt = now;
        if (recipient == null) {
            this.state = NotificationState.UNDELIVERABLE;
            this.lastError = "No valid contact details";
        } else {
            this.state = NotificationState.PENDING;
            this.nextAttemptAt = now;
        }
    }

    public void sent(String messageId, Instant at) {
        attempts++;
        state = NotificationState.SENT;
        vendorMessageId = messageId;
        sentAt = at;
        nextAttemptAt = null;
        lastError = null;
    }

    public void retry(Instant at, String reason) {
        attempts++;
        postponed(at, reason);
    }

    /** Waits without counting an attempt, for when the vendor did not take the request. */
    public void postponed(Instant at, String reason) {
        nextAttemptAt = at;
        lastError = reason;
    }

    public void failed(String reason) {
        state = NotificationState.FAILED;
        nextAttemptAt = null;
        lastError = reason;
    }

    public UUID getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getTemplate() { return template; }
    public String getPayload() { return payload; }
    public String getCorrelationId() { return correlationId; }
    public String getStatus() { return status; }
    public NotificationChannel getChannel() { return channel; }
    public NotificationState getState() { return state; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}
