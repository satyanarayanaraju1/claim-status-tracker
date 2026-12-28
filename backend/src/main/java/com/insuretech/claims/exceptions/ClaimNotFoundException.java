package com.insuretech.claims.exceptions;

public class ClaimNotFoundException extends RuntimeException {
    public ClaimNotFoundException() { super("Claim not found"); }
}
