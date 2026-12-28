package com.insuretech.workbench.handlers;

import com.insuretech.workbench.data.RepairerMessage;
import com.insuretech.workbench.enums.MessageState;
import com.insuretech.workbench.repository.RepairerMessageRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Sends queued messages outside any request or transaction. Assumes one application instance. */
@Component
public class MessageDispatcher {
    private static final Logger log = LoggerFactory.getLogger(MessageDispatcher.class);

    private final RepairerMessageRepository repository;
    private final RepairerGateway gateway;
    private final boolean enabled;

    MessageDispatcher(RepairerMessageRepository repository, RepairerGateway gateway,
                      @Value("${repairer.dispatcher.enabled}") boolean enabled) {
        this.repository = repository;
        this.gateway = gateway;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelay = 1000)
    void poll() {
        if (enabled) {
            dispatchDue();
        }
    }

    public void dispatchDue() {
        for (RepairerMessage m : repository.findTop20ByStateAndNextAttemptAtLessThanEqualOrderByCreatedAt(
                MessageState.PENDING, Instant.now())) {
            try {
                gateway.send(m.getRepairerId(), m.getClaimId(), m.getBody(), m.getId());
                m.delivered();
            } catch (RuntimeException e) {
                m.attemptFailed("Repairer system did not accept the message");
                log.warn("Message {} attempt {} failed", m.getId(), m.getAttempts());
            }
            repository.save(m);
        }
    }
}
