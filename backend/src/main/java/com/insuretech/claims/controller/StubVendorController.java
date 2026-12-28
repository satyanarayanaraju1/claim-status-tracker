package com.insuretech.claims.controller;

import com.insuretech.claims.experience.VendorMessageRequest;
import com.insuretech.claims.experience.VendorMessageResponse;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

/** Imitates the messaging vendor of Appendix B. Not part of the product. */
@RestController
@RequestMapping("/stub")
class StubVendorController {
    private static final int REQUESTS_PER_SECOND = 5;

    private final JdbcTemplate jdbc;
    private final double failureRate;
    private final long minLatencyMs;
    private final long maxLatencyMs;
    private final Deque<Long> recent = new ArrayDeque<>();

    StubVendorController(JdbcTemplate jdbc,
                         @Value("${vendor.stub.failure-rate}") double failureRate,
                         @Value("${vendor.stub.min-latency-ms}") long minLatencyMs,
                         @Value("${vendor.stub.max-latency-ms}") long maxLatencyMs) {
        this.jdbc = jdbc;
        this.failureRate = failureRate;
        this.minLatencyMs = minLatencyMs;
        this.maxLatencyMs = maxLatencyMs;
    }

    @PostMapping("/messages")
    ResponseEntity<VendorMessageResponse> send(@RequestHeader("Idempotency-Key") String key, @RequestBody VendorMessageRequest message)
            throws InterruptedException {
        if (overLimit()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, "1").build();
        }
        Thread.sleep(Duration.ofMillis(ThreadLocalRandom.current().nextLong(minLatencyMs, maxLatencyMs + 1)));
        if (ThreadLocalRandom.current().nextDouble() < failureRate) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        // A key older than 24 hours is forgotten; a newer one returns the original id and sends nothing.
        jdbc.update("delete from vendor_stub_message where received_at < now() - interval '24 hours'");
        jdbc.update("""
                insert into vendor_stub_message (idempotency_key, message_id, recipient, template, received_at)
                values (?, ?, ?, ?, now()) on conflict (idempotency_key) do nothing""",
                key, "msg-" + UUID.randomUUID(), message.recipient(), message.template());
        List<String> id = jdbc.queryForList(
                "select message_id from vendor_stub_message where idempotency_key = ?", String.class, key);
        return ResponseEntity.accepted().body(new VendorMessageResponse(id.getFirst()));
    }

    private synchronized boolean overLimit() {
        long now = System.nanoTime();
        while (!recent.isEmpty() && now - recent.peekFirst() > 1_000_000_000L) {
            recent.pollFirst();
        }
        if (recent.size() >= REQUESTS_PER_SECOND) {
            return true;
        }
        recent.addLast(now);
        return false;
    }
}
