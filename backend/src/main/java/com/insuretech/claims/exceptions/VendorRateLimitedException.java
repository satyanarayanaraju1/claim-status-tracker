package com.insuretech.claims.exceptions;

import java.time.Duration;

public class VendorRateLimitedException extends RuntimeException {
    private final Duration retryAfter;

    public VendorRateLimitedException(Duration retryAfter) {
        super("Rate limited by vendor");
        this.retryAfter = retryAfter;
    }

    public Duration retryAfter() { return retryAfter; }
}
