package com.insuretech.claims.data;

import com.insuretech.claims.enums.ClaimStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Claim {
    @Id
    private String id;
    private String customerName;
    private String email;
    private String phone;
    private boolean emailOptIn;
    private boolean smsOptIn;
    @Enumerated(EnumType.STRING)
    private ClaimStatus status;
    @Version
    private long version;
    private UUID trackingToken;
    private Instant updatedAt;

    protected Claim() {
    }

    public void moveTo(ClaimStatus next, Instant at) {
        this.status = next;
        this.updatedAt = at;
    }

    public String getId() { return id; }
    public String getCustomerName() { return customerName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public boolean isEmailOptIn() { return emailOptIn; }
    public boolean isSmsOptIn() { return smsOptIn; }
    public ClaimStatus getStatus() { return status; }
    public long getVersion() { return version; }
    public UUID getTrackingToken() { return trackingToken; }
    public Instant getUpdatedAt() { return updatedAt; }
}
