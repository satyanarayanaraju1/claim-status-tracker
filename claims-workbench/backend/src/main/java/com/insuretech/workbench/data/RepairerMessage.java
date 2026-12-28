package com.insuretech.workbench.data;

import com.insuretech.workbench.enums.MessageState;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Outbox row for a message to a repairer. */
@Entity
public class RepairerMessage {
    private static final int MAX_ATTEMPTS = 5;

    @Id
    private UUID id;
    private String claimId;
    private String repairerId;
    private String body;
    private String sentBy;
    @Enumerated(EnumType.STRING)
    private MessageState state;
    private int attempts;
    private Instant nextAttemptAt;
    private String lastError;
    private Instant createdAt;
    private Instant sentAt;

    protected RepairerMessage() {
    }

    public RepairerMessage(UUID id, String claimId, String repairerId, String body, String sentBy) {
        this.id = id;
        this.claimId = claimId;
        this.repairerId = repairerId;
        this.body = body;
        this.sentBy = sentBy;
        this.createdAt = Instant.now();
        queue();
    }

    public void queue() {
        state = MessageState.PENDING;
        attempts = 0;
        nextAttemptAt = Instant.now();
        lastError = null;
    }

    public void delivered() {
        attempts++;
        state = MessageState.SENT;
        sentAt = Instant.now();
        nextAttemptAt = null;
        lastError = null;
    }

    public void attemptFailed(String reason) {
        attempts++;
        lastError = reason;
        if (attempts >= MAX_ATTEMPTS) {
            state = MessageState.FAILED;
            nextAttemptAt = null;
        } else {
            nextAttemptAt = Instant.now().plus(Duration.ofSeconds(1L << attempts));
        }
    }

    public UUID getId() { return id; }
    public String getClaimId() { return claimId; }
    public String getRepairerId() { return repairerId; }
    public String getBody() { return body; }
    public String getSentBy() { return sentBy; }
    public MessageState getState() { return state; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public Instant getCreatedAt() { return createdAt; }
}
