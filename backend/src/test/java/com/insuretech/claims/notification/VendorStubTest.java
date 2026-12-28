package com.insuretech.claims.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.insuretech.claims.PostgresTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "vendor.stub.failure-rate=0", "vendor.stub.min-latency-ms=0", "vendor.stub.max-latency-ms=0"})
@Import(PostgresTest.class)
class VendorStubTest {
    @Autowired
    WebApplicationContext context;
    @Autowired
    JdbcTemplate jdbc;

    private MockHttpServletResponse send(MockMvc mvc, String key) throws Exception {
        return mvc.perform(post("/stub/messages").header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"recipient\":\"a@example.com\",\"template\":\"t\",\"payload\":{}}"))
                .andReturn().getResponse();
    }

    @Test
    void sendsARepeatedKeyOnceAndLimitsTheRate() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();

        MockHttpServletResponse first = send(mvc, "same");
        MockHttpServletResponse repeat = send(mvc, "same");
        assertThat(repeat.getContentAsString()).isEqualTo(first.getContentAsString());
        assertThat(jdbc.queryForObject("select count(*) from vendor_stub_message", Integer.class)).isEqualTo(1);

        for (int i = 0; i < 3; i++) {
            assertThat(send(mvc, "key-" + i).getStatus()).isEqualTo(202);
        }
        MockHttpServletResponse sixth = send(mvc, "key-6");
        assertThat(sixth.getStatus()).isEqualTo(429);
        assertThat(sixth.getHeader("Retry-After")).isEqualTo("1");
    }
}
