package com.insuretech.claims.services;

import com.insuretech.claims.data.Claim;
import com.insuretech.claims.data.StatusHistory;
import com.insuretech.claims.enums.ClaimStatus;
import com.insuretech.claims.exceptions.ClaimNotFoundException;
import com.insuretech.claims.exceptions.RuleViolationException;
import com.insuretech.claims.exceptions.StaleVersionException;
import com.insuretech.claims.exceptions.UnknownAdjusterException;
import com.insuretech.claims.experience.NotificationRequest;
import com.insuretech.claims.handlers.NotificationRequests;
import com.insuretech.claims.repository.AdjusterRepository;
import com.insuretech.claims.repository.ClaimRepository;
import com.insuretech.claims.repository.StatusHistoryRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {
    private static final Logger log = LoggerFactory.getLogger(ClaimService.class);

    private final ClaimRepository claims;
    private final StatusHistoryRepository history;
    private final AdjusterRepository adjusters;
    private final NotificationRequests notifications;
    private final Clock clock = Clock.systemUTC();

    ClaimService(ClaimRepository claims, StatusHistoryRepository history,
                 AdjusterRepository adjusters, NotificationRequests notifications) {
        this.claims = claims;
        this.history = history;
        this.adjusters = adjusters;
        this.notifications = notifications;
    }

    /** Claim update, history row and outbox rows commit together or not at all. */
    @Transactional
    public void changeStatus(String claimId, ClaimStatus target, long expectedVersion, String note,
                             String adjusterId) {
        if (!adjusters.existsById(adjusterId)) {
            throw new UnknownAdjusterException();
        }
        Claim claim = claims.findById(claimId).orElseThrow(ClaimNotFoundException::new);
        // Compares against what the adjuster saw. @Version covers the race after this read.
        if (claim.getVersion() != expectedVersion) {
            throw new StaleVersionException(claimId);
        }
        ClaimStatus from = claim.getStatus();
        if (!from.allowedNext().contains(target)) {
            throw new RuleViolationException("A claim cannot move from " + from + " to " + target);
        }
        String trimmed = note == null || note.isBlank() ? null : note.strip();
        if (target.requiresNote() && trimmed == null) {
            throw new RuleViolationException("A note is required for " + target);
        }

        Instant now = clock.instant();
        claim.moveTo(target, now);
        claims.saveAndFlush(claim);
        StatusHistory entry = history.save(new StatusHistory(claimId, from, target, trimmed, adjusterId, now));

        if (target.notifiesCustomer()) {
            Map<String, String> payload = new LinkedHashMap<>();
            payload.put("claimId", claimId);
            payload.put("status", target.name());
            // Internal notes must never reach the customer.
            if (target.requiresNote()) {
                payload.put("note", trimmed);
            }
            notifications.enqueue(new NotificationRequest(claimId, entry.getId(), target.name(),
                    claim.isEmailOptIn() ? claim.getEmail() : null,
                    claim.isSmsOptIn() ? claim.getPhone() : null,
                    payload));
        }
        log.info("Claim {} moved {} -> {} by {}", claimId, from, target, adjusterId);
    }
}
