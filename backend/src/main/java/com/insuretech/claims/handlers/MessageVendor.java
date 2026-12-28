package com.insuretech.claims.handlers;

/** The only thing the sender knows about the vendor. */
public interface MessageVendor {
    /** @return the vendor's message id */
    String send(String recipient, String template, String payloadJson, String idempotencyKey);
}
