package com.insuretech.workbench.exceptions;

public class UnknownAdjusterException extends RuntimeException {
    public UnknownAdjusterException() {
        super("Unknown adjuster");
    }
}
