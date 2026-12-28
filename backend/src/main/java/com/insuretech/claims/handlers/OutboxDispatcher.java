package com.insuretech.claims.handlers;

import com.insuretech.claims.data.Notification;
import com.insuretech.claims.enums.NotificationState;
import com.insuretech.claims.exceptions.VendorRateLimitedException;
import com.insuretech.claims.exceptions.VendorRejectedException;
import com.insuretech.claims.exceptions.VendorUnavailableException;
import com.insuretech.claims.repository.NotificationRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sends due outbox rows, one at a time. No database transaction is open during the vendor call.
 * Assumes a single application instance.
 */
@Component
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    /** Inside the vendor's 24 hour idempotency window. */
    static final Duration GIVE_UP_AFTER = Duration.ofHours(23);
    private static final Duration MAX_BACKOFF = Duration.ofMinutes(5);
    /** Keeps us under 5 requests per second. */
    private static final long MIN_GAP_MS = 220;

    private final NotificationRepository repository;
    private final MessageVendor vendor;
    private final boolean enabled;

    OutboxDispatcher(NotificationRepository repository, MessageVendor vendor,
                     @Value("${notification.dispatcher.enabled}") boolean enabled) {
        this.repository = repository;
        this.vendor = vendor;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelay = 1000)
    void poll() {
        if (enabled) {
            dispatchDue();
        }
    }

    public void dispatchDue() {
        List<Notification> due = repository.findDue(NotificationState.PENDING, Instant.now(), Limit.of(20));
        for (Notification n : due) {
            MDC.put("correlationId", n.getCorrelationId());
            try {
                if (!send(n)) {
                    return;
                }
                Thread.sleep(MIN_GAP_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } finally {
                MDC.remove("correlationId");
            }
        }
    }

    /** @return false when the rest of the batch should wait */
    private boolean send(Notification n) {
        boolean carryOn = true;
        if (n.getCreatedAt().plus(GIVE_UP_AFTER).isBefore(Instant.now())) {
            n.failed("Not delivered within " + GIVE_UP_AFTER.toHours() + " hours");
            log.warn("Notification {} gave up after {} attempts", n.getId(), n.getAttempts());
        } else {
            try {
                String messageId = vendor.send(n.getRecipient(), n.getTemplate(), n.getPayload(),
                        n.getId().toString());
                n.sent(messageId, Instant.now());
                log.info("Notification {} sent", n.getId());
            } catch (VendorRateLimitedException e) {
                n.postponed(Instant.now().plus(e.retryAfter()), e.getMessage());
                log.warn("Rate limited, pausing for {}s", e.retryAfter().toSeconds());
                carryOn = false;
            } catch (VendorRejectedException e) {
                n.failed(e.getMessage());
                log.error("Notification {} rejected", n.getId());
            } catch (RuntimeException e) {
                String reason = e instanceof VendorUnavailableException ? e.getMessage()
                        : "Unexpected error: " + e.getClass().getSimpleName();
                n.retry(Instant.now().plus(backoff(n.getAttempts())), reason);
                log.warn("Notification {} attempt {} failed: {}", n.getId(), n.getAttempts(), reason);
            }
        }
        repository.save(n);
        return carryOn;
    }

    private static Duration backoff(int previousAttempts) {
        Duration delay = Duration.ofSeconds(1L << Math.min(previousAttempts + 1, 10));
        return delay.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : delay;
    }
}
