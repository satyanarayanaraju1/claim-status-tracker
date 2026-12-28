package com.insuretech.workbench.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.insuretech.workbench.PostgresTest;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import(PostgresTest.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WorkbenchApiTest {
    @Autowired
    WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions json(String method, String url, String body) throws Exception {
        var request = method.equals("PUT") ? put(url) : post(url);
        return mvc.perform(request.header("X-Adjuster-Id", "adj-1")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions upload(String claim, String name, byte[] content) throws Exception {
        return mvc.perform(multipart("/api/claims/{id}/documents", claim)
                .file(new MockMultipartFile("file", name, "application/pdf", content))
                .header("X-Adjuster-Id", "adj-1"));
    }

    @Test
    void listsMyCaseloadWithOverdueWorkFirstAndClosedLast() throws Exception {
        mvc.perform(get("/api/claims").param("assignee", "adj-1"))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].id").value("WB-2001"))
                .andExpect(jsonPath("$[0].overdue").value(true))
                .andExpect(jsonPath("$[4].id").value("WB-2005"));
        mvc.perform(get("/api/claims").param("market", "TH")).andExpect(jsonPath("$[0].id").value("WB-2004"));
        mvc.perform(get("/api/claims").param("q", "elena")).andExpect(jsonPath("$[0].id").value("WB-2003"));
    }

    @Test
    void reportsExposurePerCurrencyWithoutClosedClaims() throws Exception {
        mvc.perform(get("/api/exposure").param("assignee", "adj-1"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.currency=='AUD')].outstanding").value(27000.0))
                .andExpect(jsonPath("$[?(@.currency=='MYR')]").isEmpty());
    }

    @Test
    void refusesAStaleStatusChange() throws Exception {
        String url = "/api/claims/WB-2001/status";
        json("POST", url, "{\"toStatus\":\"APPROVED\",\"expectedVersion\":0}").andExpect(status().isOk());
        json("POST", url, "{\"toStatus\":\"REJECTED\",\"expectedVersion\":0,\"note\":\"x\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void enforcesReserveLimitsAndRecordsTheChange() throws Exception {
        String url = "/api/claims/WB-2002/reserve";
        json("PUT", url, "{\"amount\":14000,\"expectedVersion\":0,\"reason\":\"r\"}").andExpect(status().is(422));
        json("PUT", url, "{\"amount\":700000,\"expectedVersion\":0,\"reason\":\"r\"}").andExpect(status().is(422));
        json("PUT", url, "{\"amount\":50000,\"expectedVersion\":0,\"reason\":\"New quote\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.outstanding").value(35000.0))
                .andExpect(jsonPath("$.events[0].type").value("RESERVE_CHANGED"));
        json("PUT", "/api/claims/WB-2005/reserve", "{\"amount\":4000,\"expectedVersion\":0,\"reason\":\"r\"}")
                .andExpect(status().is(422));
    }

    @Test
    void storesADocumentUnderAGeneratedNameAndServesItAsADownload() throws Exception {
        String body = upload("WB-2001", "../../quote.pdf", "%PDF-1.7 test".getBytes())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents[0].fileName").value(".._.._quote.pdf"))
                .andReturn().getResponse().getContentAsString();
        String id = body.split("\"documents\":\\[\\{\"id\":\"")[1].substring(0, 36);
        assertThat(Files.exists(Path.of("build/test-uploads", id))).isTrue();

        mvc.perform(get("/api/claims/WB-2001/documents/{d}", id))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));
        mvc.perform(get("/api/claims/WB-2002/documents/{d}", id)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsAFileThatOnlyClaimsToBeAPdf() throws Exception {
        upload("WB-2001", "a.pdf", "<html></html>".getBytes()).andExpect(status().is(422));
    }

    @Test
    void queuesARepeatedMessageOnlyOnce() throws Exception {
        String body = "{\"id\":\"11111111-1111-1111-1111-111111111111\",\"body\":\"Please quote\"}";
        json("POST", "/api/claims/WB-2001/messages", body).andExpect(status().isOk());
        json("POST", "/api/claims/WB-2001/messages", body).andExpect(jsonPath("$.messages.length()").value(1));
        json("POST", "/api/claims/WB-2003/messages",
                "{\"id\":\"22222222-2222-2222-2222-222222222222\",\"body\":\"Hi\"}").andExpect(status().is(422));
    }

    @Test
    void letsOnlyOneOfTwoSimultaneousReserveChangesWin() throws Exception {
        var start = new java.util.concurrent.CountDownLatch(1);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var results = java.util.stream.Stream.of(9000, 9500).map(amount -> pool.submit(() -> {
                start.await();
                return json("PUT", "/api/claims/WB-2001/reserve",
                        "{\"amount\":" + amount + ",\"expectedVersion\":0,\"reason\":\"r\"}")
                        .andReturn().getResponse().getStatus();
            })).toList();
            start.countDown();
            assertThat(java.util.List.of(results.get(0).get(), results.get(1).get()))
                    .containsExactlyInAnyOrder(200, 409);
        }
    }

    @Test
    void refusesToRetryAMessageWithoutAnAdjuster() throws Exception {
        mvc.perform(post("/api/claims/WB-2001/messages/{id}/retry", java.util.UUID.randomUUID()))
                .andExpect(status().isBadRequest());
    }
}
