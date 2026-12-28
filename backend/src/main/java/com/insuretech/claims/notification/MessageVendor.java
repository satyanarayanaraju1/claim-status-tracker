package com.insuretech.claims.notification;

import java.time.Duration;

/** The only thing the sender knows about the vendor. */
public interface MessageVendor {
    /** @return the vendor's message id */
    String send(String recipient, String template, String payloadJson, String idempotencyKey);

    /** Worth retrying: 5xx, timeout or network failure. The message may or may not have been sent. */
    class Unavailable extends RuntimeException {
        public Unavailable(String reason) { super(reason); }
    }

    class RateLimited extends RuntimeException {
        private final Duration retryAfter;

        public RateLimited(Duration retryAfter) {
            super("Rate limited by vendor");
            this.retryAfter = retryAfter;
        }

        public Duration retryAfter() { return retryAfter; }
    }

    /** Retrying the same request cannot succeed. */
    class Rejected extends RuntimeException {
        public Rejected(String reason) { super(reason); }
    }
}
