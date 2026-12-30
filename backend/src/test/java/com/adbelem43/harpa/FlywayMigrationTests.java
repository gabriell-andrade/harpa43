package com.adbelem43.harpa;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class FlywayMigrationTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void allMigrationsAppliedWithSuccess() {
		List<Boolean> successes = jdbcTemplate.queryForList(
				"select success from flyway_schema_history where version in ('1', '2', '3', '4') order by installed_rank",
				Boolean.class);
		assertThat(successes).containsExactly(true, true, true, true);
	}

}
