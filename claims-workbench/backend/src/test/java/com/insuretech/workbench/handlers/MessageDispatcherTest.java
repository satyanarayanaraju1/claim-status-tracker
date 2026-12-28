package com.insuretech.workbench.handlers;

import static org.assertj.core.api.Assertions.assertThat;

import com.insuretech.workbench.PostgresTest;
import com.insuretech.workbench.data.RepairerMessage;
import com.insuretech.workbench.enums.MessageState;
import com.insuretech.workbench.repository.RepairerMessageRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = "repairer.stub.failure-rate=1")
@Import(PostgresTest.class)
class MessageDispatcherTest {
    @Autowired
    MessageDispatcher dispatcher;
    @Autowired
    RepairerMessageRepository messages;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void retriesAndThenMarksTheMessageFailed() {
        UUID id = UUID.randomUUID();
        messages.save(new RepairerMessage(id, "WB-2001", "rep-sg", "hello", "adj-1"));

        dispatcher.dispatchDue();
        assertThat(messages.findById(id).orElseThrow().getState()).isEqualTo(MessageState.PENDING);

        for (int i = 0; i < 4; i++) {
            jdbc.update("update repairer_message set next_attempt_at = now()");
            dispatcher.dispatchDue();
        }
        RepairerMessage failed = messages.findById(id).orElseThrow();
        assertThat(failed.getState()).isEqualTo(MessageState.FAILED);
        assertThat(failed.getAttempts()).isEqualTo(5);
    }
}
