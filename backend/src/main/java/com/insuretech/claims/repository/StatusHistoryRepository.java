package com.insuretech.claims.repository;

import com.insuretech.claims.data.StatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
    List<StatusHistory> findByClaimIdOrderById(String claimId);
}
