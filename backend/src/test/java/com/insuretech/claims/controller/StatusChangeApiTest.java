package com.insuretech.claims.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@org.springframework.context.annotation.Import(com.insuretech.claims.PostgresTest.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class StatusChangeApiTest {
    @Autowired
    WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions change(String claimId, String target, long version, String note) throws Exception {
        String noteJson = note == null ? "" : ",\"note\":\"" + note + "\"";
        return mvc.perform(post("/api/claims/{id}/status", claimId)
                .header("X-Adjuster-Id", "adj-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"toStatus\":\"" + target + "\",\"expectedVersion\":" + version + noteJson + "}"));
    }

    @Test
    void recordsHistoryAndQueuesOneNotificationPerChannel() throws Exception {
        change("CLM-1001", "REJECTED", 0, "Policy lapsed")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.history[1].fromStatus").value("LODGED"))
                .andExpect(jsonPath("$.history[1].changedBy").value("adj-1"))
                .andExpect(jsonPath("$.notifications[?(@.status=='REJECTED')].channel").value(
                        org.hamcrest.Matchers.containsInAnyOrder("EMAIL", "SMS")));
    }

    @Test
    void rejectsAnInvalidTransition() throws Exception {
        change("CLM-1001", "SETTLED", 0, null).andExpect(status().is(422));
    }

    @Test
    void requiresAReasonToReject() throws Exception {
        change("CLM-1001", "REJECTED", 0, "  ").andExpect(status().is(422));
    }

    @Test
    void reportsAStaleVersionWithTheCurrentClaim() throws Exception {
        change("CLM-1002", "APPROVED", 0, null).andExpect(status().isOk());

        change("CLM-1002", "REJECTED", 0, "Too late")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.current.status").value("APPROVED"))
                .andExpect(jsonPath("$.current.version").value(1));
    }

    @Test
    void letsOnlyOneOfTwoSimultaneousChangesWin() throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = List.of("APPROVED", "AWAITING_DOCUMENTS").stream()
                    .map(target -> pool.submit(() -> {
                        start.await();
                        return change("CLM-1002", target, 0, "Photos").andReturn().getResponse().getStatus();
                    }))
                    .toList();
            start.countDown();

            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 409);
        }
        mvc.perform(get("/api/claims/CLM-1002")).andExpect(jsonPath("$.history.length()").value(2));
    }

    @Test
    void marksAClaimWithoutContactDetailsAsUndeliverable() throws Exception {
        change("CLM-1003", "UNDER_ASSESSMENT", 0, null).andExpect(status().isOk());
        change("CLM-1003", "APPROVED", 1, "internal remark")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifications[1].state").value("UNDELIVERABLE"));
    }

    @Test
    void keepsInternalNotesAndStaffIdsOutOfTheCustomerView() throws Exception {
        change("CLM-1002", "APPROVED", 0, "internal remark").andExpect(status().isOk());

        String body = mvc.perform(get("/api/track/7b0c2f4e-1a55-4c7e-9d0a-3f6a1e2b1002"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains("Your claim is approved").doesNotContain("internal remark", "adj-1", "marcus");
    }

    @Test
    void findsClaimsWithAndWithoutFilters() throws Exception {
        mvc.perform(get("/api/claims")).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/claims").param("q", "priya")).andExpect(jsonPath("$[0].id").value("CLM-1001"));
        mvc.perform(get("/api/claims").param("status", "UNDER_ASSESSMENT"))
                .andExpect(jsonPath("$[0].id").value("CLM-1002"));
    }
}
