package com.insuretech.claims.repository;

import com.insuretech.claims.data.Notification;
import com.insuretech.claims.enums.NotificationState;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByClaimIdOrderByHistoryIdAscChannelAsc(String claimId);

    /** Due rows, skipping any that has an earlier unsent message for the same claim and channel. */
    @Query("""
            select n from Notification n
            where n.state = :pending and n.nextAttemptAt <= :now
              and not exists (select 1 from Notification e
                              where e.claimId = n.claimId and e.channel = n.channel
                                and e.state = :pending and e.historyId < n.historyId)
            order by n.nextAttemptAt, n.historyId""")
    List<Notification> findDue(NotificationState pending, Instant now, Limit limit);
}
