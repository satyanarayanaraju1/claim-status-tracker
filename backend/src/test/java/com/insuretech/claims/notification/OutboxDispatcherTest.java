package com.insuretech.claims.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.insuretech.claims.PostgresTest;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The sender against a scripted vendor, so each failure happens exactly when we want it. */
@SpringBootTest
@Import(PostgresTest.class)
class OutboxDispatcherTest {
    private record Reply(int status, long delayMs) {
    }

    private static final Queue<Reply> script = new ConcurrentLinkedQueue<>();
    private static final List<String> keys = new CopyOnWriteArrayList<>();
    private static final HttpServer vendor = startVendor();

    private static HttpServer startVendor() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(Executors.newCachedThreadPool());
            server.createContext("/messages", exchange -> {
                keys.add(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
                exchange.getRequestBody().readAllBytes();
                Reply reply = script.isEmpty() ? new Reply(202, 0) : script.poll();
                try {
                    Thread.sleep(reply.delayMs());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                byte[] body = "{\"messageId\":\"msg-1\"}".getBytes();
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                if (reply.status() == 429) {
                    exchange.getResponseHeaders().add("Retry-After", "30");
                }
                exchange.sendResponseHeaders(reply.status(), body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void vendorUrl(DynamicPropertyRegistry registry) {
        registry.add("vendor.base-url", () -> "http://127.0.0.1:" + vendor.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        vendor.stop(0);
    }

    @Autowired
    OutboxDispatcher dispatcher;
    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void oneEmailDue() {
        script.clear();
        keys.clear();
        jdbc.update("delete from notification");
        jdbc.update("""
                insert into notification (id, claim_id, history_id, status, channel, recipient, template, payload,
                                          state, attempts, next_attempt_at, created_at)
                select gen_random_uuid(), claim_id, id, 'LODGED', 'EMAIL', 'a@example.com', 't', '{}',
                       'PENDING', 0, now(), now()
                from status_history where claim_id = 'CLM-1001' order by id limit 1""");
    }

    private Map<String, Object> row() {
        return jdbc.queryForMap("select * from notification order by history_id limit 1");
    }

    private void makeDue() {
        jdbc.update("update notification set next_attempt_at = now() where state = 'PENDING'");
    }

    @Test
    void sendsOnceAndRecordsTheVendorId() {
        dispatcher.dispatchDue();
        dispatcher.dispatchDue();

        assertThat(row()).containsEntry("state", "SENT").containsEntry("vendor_message_id", "msg-1");
        assertThat(keys).containsExactly(row().get("id").toString());
    }

    @Test
    void retriesA503LaterWithTheSameKey() {
        script.add(new Reply(503, 0));
        dispatcher.dispatchDue();
        assertThat(row()).containsEntry("state", "PENDING").containsEntry("attempts", 1);

        dispatcher.dispatchDue();
        assertThat(keys).as("not before the backoff has passed").hasSize(1);

        makeDue();
        dispatcher.dispatchDue();
        assertThat(row()).containsEntry("state", "SENT").containsEntry("attempts", 2);
        assertThat(keys).hasSize(2).containsOnly(row().get("id").toString());
    }

    @Test
    void retriesATimeoutWithTheSameKey() {
        script.add(new Reply(202, 1500));
        dispatcher.dispatchDue();
        assertThat(row()).containsEntry("state", "PENDING");

        makeDue();
        dispatcher.dispatchDue();
        assertThat(row()).containsEntry("state", "SENT");
        assertThat(keys).hasSize(2).containsOnly(row().get("id").toString());
    }

    @Test
    void honoursRetryAfterWithoutCountingAnAttempt() {
        script.add(new Reply(429, 0));
        dispatcher.dispatchDue();

        assertThat(row()).containsEntry("state", "PENDING").containsEntry("attempts", 0);
        assertThat(jdbc.queryForObject(
                "select next_attempt_at > now() + interval '25 seconds' from notification", Boolean.class)).isTrue();
    }

    @Test
    void givesUpBeforeTheIdempotencyWindowCloses() {
        jdbc.update("update notification set created_at = now() - interval '24 hours'");
        dispatcher.dispatchDue();

        assertThat(row()).containsEntry("state", "FAILED");
        assertThat(keys).isEmpty();
    }

    @Test
    void holdsALaterMessageUntilTheEarlierOneHasGone() {
        jdbc.update("""
                insert into status_history (claim_id, to_status, changed_by, changed_at)
                values ('CLM-1001', 'REJECTED', 'adj-1', now())""");
        jdbc.update("""
                insert into notification (id, claim_id, history_id, status, channel, recipient, template, payload,
                                          state, attempts, next_attempt_at, created_at)
                select gen_random_uuid(), 'CLM-1001', max(id), 'REJECTED', 'EMAIL', 'a@example.com', 't', '{}',
                       'PENDING', 0, now(), now() from status_history where claim_id = 'CLM-1001'""");
        script.add(new Reply(503, 0));

        dispatcher.dispatchDue();
        dispatcher.dispatchDue();

        assertThat(keys).containsExactly(row().get("id").toString());
    }
}
