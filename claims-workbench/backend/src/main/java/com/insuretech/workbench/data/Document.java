package com.insuretech.workbench.data;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

@Entity
public class Document {
    @Id
    private UUID id;
    private String claimId;
    private String fileName;
    private String contentType;
    private long sizeBytes;
    private String storageKey;
    private String uploadedBy;
    private Instant uploadedAt;

    protected Document() {
    }

    public Document(UUID id, String claimId, String fileName, String contentType, long sizeBytes,
                    String storageKey, String uploadedBy) {
        this.id = id;
        this.claimId = claimId;
        this.fileName = fileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.storageKey = storageKey;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getClaimId() { return claimId; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public String getStorageKey() { return storageKey; }
    public String getUploadedBy() { return uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
}
