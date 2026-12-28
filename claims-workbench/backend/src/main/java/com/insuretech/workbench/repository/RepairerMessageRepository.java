package com.insuretech.workbench.repository;

import com.insuretech.workbench.data.RepairerMessage;
import com.insuretech.workbench.enums.MessageState;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairerMessageRepository extends JpaRepository<RepairerMessage, UUID> {
    List<RepairerMessage> findByClaimIdOrderByCreatedAt(String claimId);

    List<RepairerMessage> findTop20ByStateAndNextAttemptAtLessThanEqualOrderByCreatedAt(MessageState state,
                                                                                        Instant now);
}
