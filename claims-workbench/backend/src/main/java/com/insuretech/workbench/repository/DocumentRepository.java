package com.insuretech.workbench.repository;

import com.insuretech.workbench.data.Document;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByClaimIdOrderByUploadedAtDesc(String claimId);
}
