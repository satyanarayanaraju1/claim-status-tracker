package com.insuretech.claims.exceptions;

public class StaleVersionException extends RuntimeException {
    private final String claimId;

    public StaleVersionException(String claimId) {
        super("The claim was changed by someone else");
        this.claimId = claimId;
    }

    public String claimId() { return claimId; }
}
