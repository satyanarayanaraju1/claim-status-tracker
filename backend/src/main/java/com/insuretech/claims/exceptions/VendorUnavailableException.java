package com.insuretech.claims.exceptions;

/** Worth retrying: 5xx, timeout or network failure. The message may or may not have been sent. */
public class VendorUnavailableException extends RuntimeException {
    public VendorUnavailableException(String reason) { super(reason); }
}
