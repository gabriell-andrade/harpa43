package com.adbelem43.harpa;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;

/** Migration V4: remove os hinos de exemplo da V3 só quando não há outro hino. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.flyway.clean-disabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SeedRemovalMigrationTests {

	@Autowired
	private Flyway flyway;

	@Autowired
	private JdbcClient jdbcClient;

	@BeforeEach
	void migrateUpToSeed() {
		flyway.clean();
		Flyway.configure().configuration(flyway.getConfiguration()).target("3").load().migrate();
	}

	private long count(String table) {
		return jdbcClient.sql("select count(*) from " + table).query(Long.class).single();
	}

	private List<Integer> numbers() {
		return jdbcClient.sql("select number from hymn order by number").query(Integer.class).list();
	}

	@Test
	void databaseWithOnlyTheSeedEndsUpEmpty() {
		assertThat(numbers()).containsExactly(7, 467);

		flyway.migrate();

		assertThat(count("hymn")).isZero();
		assertThat(count("hymn_block")).isZero();
	}

	@Test
	void databaseWithOtherHymnsLosesNothing() {
		long id = jdbcClient.sql("insert into hymn (number, title) values (1, 'Hino fictício') returning id")
				.query(Long.class)
				.single();
		jdbcClient.sql("insert into hymn_block (hymn_id, position, type, lines) "
				+ "values (:id, 1, 'VERSE', array['linha inventada'])")
				.param("id", id)
				.update();
		long blocksBefore = count("hymn_block");

		flyway.migrate();

		assertThat(numbers()).containsExactly(1, 7, 467);
		assertThat(count("hymn_block")).isEqualTo(blocksBefore);
	}
}
