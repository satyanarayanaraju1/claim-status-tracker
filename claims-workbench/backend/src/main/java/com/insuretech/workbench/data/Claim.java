package com.insuretech.workbench.data;

import com.insuretech.workbench.enums.ClaimStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
public class Claim {
    @Id
    private String id;
    private String market;
    private String line;
    private String claimantName;
    private String claimantEmail;
    private String claimantPhone;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_number")
    private Policy policy;
    private String description;
    private LocalDate incidentDate;
    private Instant lodgedAt;
    @Enumerated(EnumType.STRING)
    private ClaimStatus status;
    private String assigneeId;
    private String repairerId;
    private BigDecimal reserve;
    private BigDecimal paid;
    private LocalDate nextActionDue;
    @Version
    private long version;
    private Instant updatedAt;

    public void moveTo(ClaimStatus next, Instant at) {
        status = next;
        // A closed claim has nothing left to do; settling pays the reserve.
        if (next.closed()) {
            nextActionDue = null;
        }
        if (next == ClaimStatus.SETTLED) {
            paid = reserve;
        }
        updatedAt = at;
    }

    public void changeReserve(BigDecimal amount, Instant at) {
        reserve = amount;
        updatedAt = at;
    }

    public BigDecimal outstanding() {
        return status.closed() ? BigDecimal.ZERO : reserve.subtract(paid);
    }

    public String getId() { return id; }
    public String getMarket() { return market; }
    public String getLine() { return line; }
    public String getClaimantName() { return claimantName; }
    public String getClaimantEmail() { return claimantEmail; }
    public String getClaimantPhone() { return claimantPhone; }
    public Policy getPolicy() { return policy; }
    public String getDescription() { return description; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public Instant getLodgedAt() { return lodgedAt; }
    public ClaimStatus getStatus() { return status; }
    public String getRepairerId() { return repairerId; }
    public BigDecimal getReserve() { return reserve; }
    public BigDecimal getPaid() { return paid; }
    public LocalDate getNextActionDue() { return nextActionDue; }
    public long getVersion() { return version; }
}
