package com.insuretech.workbench.handlers;

import java.util.UUID;

/** The only thing the sender knows about a repairer partner. */
public interface RepairerGateway {
    /** @throws RuntimeException when the message was not accepted */
    void send(String repairerId, String claimId, String body, UUID messageId);
}
