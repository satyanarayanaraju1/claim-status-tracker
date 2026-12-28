package com.insuretech.claims;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@org.springframework.context.annotation.Import(com.insuretech.claims.PostgresTest.class)
class ClaimsApplicationTests {

	@Test
	void contextLoads() {
	}

}
