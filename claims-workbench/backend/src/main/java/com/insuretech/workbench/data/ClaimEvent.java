package com.insuretech.workbench.data;

import jakarta.persistence.*;
import java.time.Instant;

/** Append-only timeline and audit trail. */
@Entity
public class ClaimEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String claimId;
    private String type;
    private String detail;
    private String actor;
    private Instant at;

    protected ClaimEvent() {
    }

    public ClaimEvent(String claimId, String type, String detail, String actor) {
        this.claimId = claimId;
        this.type = type;
        this.detail = detail;
        this.actor = actor;
        this.at = Instant.now();
    }

    public String getType() { return type; }
    public String getDetail() { return detail; }
    public String getActor() { return actor; }
    public Instant getAt() { return at; }
}
