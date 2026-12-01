package com.warmhome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional(readOnly = true)
@EnabledIfSystemProperty(named = "liveDb", matches = "true")
class LiveDatabaseConnectivityTests {
	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void connectsToWarmHomeAndFindsCoreTables() {
		assertEquals("warm-home", jdbcTemplate.queryForObject("SELECT DATABASE()", String.class));
		List<String> tables = jdbcTemplate.queryForList("SHOW TABLES", String.class);
		assertTrue(tables.containsAll(List.of("sys_user", "pet", "foster_family", "foster_order", "adoption_profile", "adoption_application")));
	}
}
