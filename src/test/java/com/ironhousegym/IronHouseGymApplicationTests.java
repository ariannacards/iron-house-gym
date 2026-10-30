package com.ironhousegym;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@org.junit.jupiter.api.Tag("database")
@SpringBootTest(properties={
 "spring.datasource.url=${GYM_TEST_DB_URL:jdbc:postgresql://localhost:5432/irongym_test}",
 "spring.datasource.username=${GYM_TEST_DB_USER:postgres}",
 "spring.datasource.password=${GYM_TEST_DB_PASSWORD:}"
})
class IronHouseGymApplicationTests {

	@Test
	void contextLoads() {
	}

}
