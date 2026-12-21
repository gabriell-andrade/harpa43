package com.adbelem43.harpa.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import com.adbelem43.harpa.HymnFixtures;
import com.adbelem43.harpa.TestcontainersConfiguration;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class HymnRepositoryTests {

	@Autowired
	private HymnRepository repository;

	@Autowired
	private JdbcClient jdbcClient;

	@Test
	void findsHymn7FromSeed() {
		Optional<Hymn> hymn = repository.findByNumber(7);

		assertThat(hymn).isPresent();
		assertThat(hymn.get().blocks()).hasSize(8);
		assertThat(hymn.get()).isEqualTo(HymnFixtures.hymn7());
	}

	@Test
	void findsHymn467FromSeed() {
		Optional<Hymn> hymn = repository.findByNumber(467);

		assertThat(hymn).isPresent();
		assertThat(hymn.get().blocks()).hasSize(8);
		assertThat(hymn.get()).isEqualTo(HymnFixtures.hymn467());
	}

	@Test
	void returnsEmptyWhenHymnDoesNotExist() {
		assertThat(repository.findByNumber(9999)).isEmpty();
	}

	@Test
	void readsHymnWithoutChorus() {
		long id = insertHymn(90001, "Hino sem coro");
		insertBlock(id, 1, "VERSE", "a1", "a2");
		insertBlock(id, 2, "VERSE", "b1", "b2");

		Hymn hymn = repository.findByNumber(90001).orElseThrow();

		assertThat(hymn.title()).isEqualTo("Hino sem coro");
		assertThat(hymn.blocks()).containsExactly(
				new HymnBlock(BlockType.VERSE, List.of("a1", "a2")),
				new HymnBlock(BlockType.VERSE, List.of("b1", "b2")));
	}

	@Test
	void readsHymnWithTwoDifferentChoruses() {
		long id = insertHymn(90002, "Hino com dois coros");
		insertBlock(id, 1, "VERSE", "v1");
		insertBlock(id, 2, "CHORUS", "coro A");
		insertBlock(id, 3, "VERSE", "v2");
		insertBlock(id, 4, "CHORUS", "coro B");

		Hymn hymn = repository.findByNumber(90002).orElseThrow();

		assertThat(hymn.blocks()).containsExactly(
				new HymnBlock(BlockType.VERSE, List.of("v1")),
				new HymnBlock(BlockType.CHORUS, List.of("coro A")),
				new HymnBlock(BlockType.VERSE, List.of("v2")),
				new HymnBlock(BlockType.CHORUS, List.of("coro B")));
	}

	@Test
	void ordersBlocksByPositionNotById() {
		long id = insertHymn(90003, "Fora de ordem");
		insertBlock(id, 3, "VERSE", "terceiro");
		insertBlock(id, 1, "VERSE", "primeiro");
		insertBlock(id, 2, "CHORUS", "segundo");

		Hymn hymn = repository.findByNumber(90003).orElseThrow();

		assertThat(hymn.blocks()).extracting(b -> b.lines().get(0))
				.containsExactly("primeiro", "segundo", "terceiro");
	}

	private long insertHymn(int number, String title) {
		return jdbcClient.sql("insert into hymn (number, title) values (:number, :title) returning id")
				.param("number", number)
				.param("title", title)
				.query(Long.class)
				.single();
	}

	private void insertBlock(long hymnId, int position, String type, String... lines) {
		jdbcClient.sql("insert into hymn_block (hymn_id, position, type, lines) "
				+ "values (:hymnId, :position, :type, string_to_array(:lines, '|'))")
				.param("hymnId", hymnId)
				.param("position", position)
				.param("type", type)
				.param("lines", String.join("|", lines))
				.update();
	}
}
