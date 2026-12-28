package com.insuretech.workbench.services;

import com.insuretech.workbench.data.Claim;
import com.insuretech.workbench.data.ClaimEvent;
import com.insuretech.workbench.data.RepairerMessage;
import com.insuretech.workbench.enums.ClaimStatus;
import com.insuretech.workbench.enums.MessageState;
import com.insuretech.workbench.exceptions.*;
import com.insuretech.workbench.repository.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every change to a claim goes through here, with its timeline entry in the same transaction. */
@Service
@Transactional
public class ClaimService {
    private final ClaimRepository claims;
    private final ClaimEventRepository events;
    private final AdjusterRepository adjusters;
    private final RepairerMessageRepository messages;

    ClaimService(ClaimRepository claims, ClaimEventRepository events, AdjusterRepository adjusters,
                 RepairerMessageRepository messages) {
        this.claims = claims;
        this.events = events;
        this.adjusters = adjusters;
        this.messages = messages;
    }

    public void changeStatus(String claimId, ClaimStatus target, long expectedVersion, String note, String actor) {
        Claim claim = current(claimId, expectedVersion, actor);
        ClaimStatus from = claim.getStatus();
        if (!from.allowedNext().contains(target)) {
            throw new RuleViolationException("A claim cannot move from " + from + " to " + target);
        }
        boolean hasNote = note != null && !note.isBlank();
        if (target.requiresNote() && !hasNote) {
            throw new RuleViolationException("A note is required for " + target);
        }
        claim.moveTo(target, Instant.now());
        claims.saveAndFlush(claim);
        record(claimId, "STATUS_CHANGED", from + " to " + target + (hasNote ? ": " + note.strip() : ""), actor);
    }

    public void changeReserve(String claimId, BigDecimal amount, long expectedVersion, String reason, String actor) {
        Claim claim = current(claimId, expectedVersion, actor);
        if (claim.getStatus().closed()) {
            throw new RuleViolationException("The claim is closed");
        }
        if (amount.compareTo(claim.getPaid()) < 0) {
            throw new RuleViolationException("The reserve cannot be less than the amount already paid");
        }
        if (amount.compareTo(claim.getPolicy().getSumInsured()) > 0) {
            throw new RuleViolationException("The reserve cannot exceed the sum insured");
        }
        BigDecimal before = claim.getReserve();
        claim.changeReserve(amount, Instant.now());
        claims.saveAndFlush(claim);
        record(claimId, "RESERVE_CHANGED", before.toPlainString() + " to " + amount.toPlainString() + " "
                + claim.getPolicy().getCurrency() + ": " + reason.strip(), actor);
    }

    public void sendMessage(String claimId, UUID messageId, String body, String actor) {
        requireAdjuster(actor);
        Claim claim = claims.findById(claimId).orElseThrow(() -> new NotFoundException("Claim"));
        var existing = messages.findById(messageId);
        if (existing.isPresent()) {
            if (!existing.get().getClaimId().equals(claimId)) {
                throw new RuleViolationException("That message id is already used");
            }
            return; // the client repeated a request that had already succeeded
        }
        if (claim.getRepairerId() == null) {
            throw new RuleViolationException("No repairer is assigned to this claim");
        }
        messages.save(new RepairerMessage(messageId, claimId, claim.getRepairerId(), body.strip(), actor));
        record(claimId, "MESSAGE_QUEUED", "Message to repairer", actor);
    }

    public void retryMessage(String claimId, UUID messageId, String actor) {
        requireAdjuster(actor);
        RepairerMessage message = messages.findById(messageId)
                .filter(m -> m.getClaimId().equals(claimId))
                .orElseThrow(() -> new NotFoundException("Message"));
        if (message.getState() != MessageState.FAILED) {
            throw new RuleViolationException("Only a failed message can be retried");
        }
        message.queue();
        record(claimId, "MESSAGE_QUEUED", "Failed message to repairer queued again", actor);
    }

    public void requireAdjuster(String actor) {
        if (!adjusters.existsById(actor)) {
            throw new UnknownAdjusterException();
        }
    }

    private Claim current(String claimId, long expectedVersion, String actor) {
        requireAdjuster(actor);
        Claim claim = claims.findById(claimId).orElseThrow(() -> new NotFoundException("Claim"));
        if (claim.getVersion() != expectedVersion) {
            throw new StaleVersionException();
        }
        return claim;
    }

    private void record(String claimId, String type, String detail, String actor) {
        events.save(new ClaimEvent(claimId, type, detail, actor));
    }
}
