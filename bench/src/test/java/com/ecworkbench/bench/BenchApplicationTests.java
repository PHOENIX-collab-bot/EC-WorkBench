package com.ec.workbench;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.password=unused-test-password",
        "jwt.secret=test-only-signing-key-at-least-32-bytes-long"
})
class BenchApplicationTests {

	@Test
	void contextLoads() {
	}

}
