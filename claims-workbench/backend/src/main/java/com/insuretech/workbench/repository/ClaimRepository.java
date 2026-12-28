package com.insuretech.workbench.repository;

import com.insuretech.workbench.data.Claim;
import com.insuretech.workbench.enums.ClaimStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClaimRepository extends JpaRepository<Claim, String> {
    @Query("""
            select c from Claim c join fetch c.policy
            where (:assignee is null or c.assigneeId = :assignee)
              and (:status is null or c.status = :status)
              and (:market is null or c.market = :market)
              and (:q is null or lower(c.id) like :q or lower(c.claimantName) like :q)
            order by c.nextActionDue asc nulls last, c.lodgedAt asc""")
    List<Claim> caseload(String assignee, ClaimStatus status, String market, String q);
}
