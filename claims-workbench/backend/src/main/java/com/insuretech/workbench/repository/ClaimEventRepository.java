package com.insuretech.workbench.repository;

import com.insuretech.workbench.data.ClaimEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimEventRepository extends JpaRepository<ClaimEvent, Long> {
    List<ClaimEvent> findByClaimIdOrderByIdDesc(String claimId);
}
