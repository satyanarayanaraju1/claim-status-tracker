package com.insuretech.claims.claim;

public final class ClaimExceptions {
    private ClaimExceptions() {
    }

    public static class NotFound extends RuntimeException {
        public NotFound() { super("Claim not found"); }
    }

    public static class UnknownAdjuster extends RuntimeException {
        public UnknownAdjuster() { super("Unknown adjuster"); }
    }

    public static class StaleVersion extends RuntimeException {
        private final String claimId;

        public StaleVersion(String claimId) {
            super("The claim was changed by someone else");
            this.claimId = claimId;
        }

        public String claimId() { return claimId; }
    }

    public static class RuleViolation extends RuntimeException {
        public RuleViolation(String message) { super(message); }
    }
}
