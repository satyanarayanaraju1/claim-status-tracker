package com.insuretech.workbench.exceptions;

public class StaleVersionException extends RuntimeException {
    public StaleVersionException() {
        super("The claim was changed by someone else");
    }
}
