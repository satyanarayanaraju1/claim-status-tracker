package com.insuretech.workbench.handlers;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Stands in for the partner integration and fails some calls on purpose. */
@Component
class StubRepairerGateway implements RepairerGateway {
    private static final Logger log = LoggerFactory.getLogger(StubRepairerGateway.class);
    private final double failureRate;

    StubRepairerGateway(@Value("${repairer.stub.failure-rate}") double failureRate) {
        this.failureRate = failureRate;
    }

    @Override
    public void send(String repairerId, String claimId, String body, UUID messageId) {
        if (ThreadLocalRandom.current().nextDouble() < failureRate) {
            throw new IllegalStateException("Repairer system unavailable");
        }
        log.info("Message {} for claim {} accepted by {}", messageId, claimId, repairerId);
    }
}
