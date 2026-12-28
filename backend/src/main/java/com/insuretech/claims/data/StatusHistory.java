package com.insuretech.claims.data;

import com.insuretech.claims.enums.ClaimStatus;
import jakarta.persistence.*;
import java.time.Instant;

/** Append-only audit trail. */
@Entity
@Table(name = "status_history")
public class StatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String claimId;
    @Enumerated(EnumType.STRING)
    private ClaimStatus fromStatus;
    @Enumerated(EnumType.STRING)
    private ClaimStatus toStatus;
    private String note;
    private String changedBy;
    private Instant changedAt;

    protected StatusHistory() {
    }

    public StatusHistory(String claimId, ClaimStatus from, ClaimStatus to, String note, String changedBy, Instant at) {
        this.claimId = claimId;
        this.fromStatus = from;
        this.toStatus = to;
        this.note = note;
        this.changedBy = changedBy;
        this.changedAt = at;
    }

    public Long getId() { return id; }
    public ClaimStatus getFromStatus() { return fromStatus; }
    public ClaimStatus getToStatus() { return toStatus; }
    public String getNote() { return note; }
    public String getChangedBy() { return changedBy; }
    public Instant getChangedAt() { return changedAt; }
}
