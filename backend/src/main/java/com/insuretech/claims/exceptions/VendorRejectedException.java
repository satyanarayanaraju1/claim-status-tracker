package com.insuretech.claims.exceptions;

/** Retrying the same request cannot succeed. */
public class VendorRejectedException extends RuntimeException {
    public VendorRejectedException(String reason) { super(reason); }
}
