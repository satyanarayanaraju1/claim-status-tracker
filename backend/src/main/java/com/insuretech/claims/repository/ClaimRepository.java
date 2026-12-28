package com.insuretech.claims.repository;

import com.insuretech.claims.data.Claim;
import com.insuretech.claims.enums.ClaimStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClaimRepository extends JpaRepository<Claim, String> {
    @Query("""
            select c from Claim c
            where (:status is null or c.status = :status)
              and (:q is null or lower(c.id) like :q or lower(c.customerName) like :q)
            order by c.id""")
    List<Claim> search(String q, ClaimStatus status);

    Optional<Claim> findByTrackingToken(UUID trackingToken);
}
