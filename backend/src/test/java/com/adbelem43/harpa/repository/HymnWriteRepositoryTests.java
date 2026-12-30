package com.adbelem43.harpa.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import com.adbelem43.harpa.TestcontainersConfiguration;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class HymnWriteRepositoryTests {

	@Autowired
	private HymnWriteRepository writeRepository;

	@Autowired
	private HymnRepository readRepository;

	@Autowired
	private JdbcClient jdbcClient;

	private static Hymn hymn(int number, String title, HymnBlock... blocks) {
		return new Hymn(number, title, List.of(blocks));
	}

	private static HymnBlock verse(String... lines) {
		return new HymnBlock(BlockType.VERSE, List.of(lines));
	}

	private static HymnBlock chorus(String... lines) {
		return new HymnBlock(BlockType.CHORUS, List.of(lines));
	}

	private long idOf(int number) {
		return jdbcClient.sql("select id from hymn where number = :n").param("n", number).query(Long.class).single();
	}

	@Test
	void insertsNewHymnWithBlocks() {
		Hymn hymn = hymn(90010, "Hino novo", verse("a1", "a2"), chorus("c1"), verse("b1"));

		writeRepository.save(hymn);

		assertThat(readRepository.findByNumber(90010)).contains(hymn);
	}

	@Test
	void updateKeepsIdAndReplacesBlocksWithPositionsFromOne() {
		writeRepository.save(hymn(90011, "Antes", verse("a1"), chorus("c1"), verse("b1"), chorus("c1")));
		long idBefore = idOf(90011);

		Hymn updated = hymn(90011, "Depois", verse("x1", "x2"), chorus("y1"));
		writeRepository.save(updated);

		assertThat(idOf(90011)).isEqualTo(idBefore);
		assertThat(readRepository.findByNumber(90011)).contains(updated);
		List<Integer> positions = jdbcClient
				.sql("select position from hymn_block where hymn_id = :id order by position")
				.param("id", idBefore).query(Integer.class).list();
		assertThat(positions).containsExactly(1, 2);
	}

	@Test
	void keepsSpecialCharactersInLines() {
		Hymn hymn = hymn(90012, "Especiais", verse("Disse: \"vem\" \\ barra", "{chaves}, virgula", "NULL"));

		writeRepository.save(hymn);

		assertThat(readRepository.findByNumber(90012)).contains(hymn);
	}

	@Test
	void listsNumbersAndCounts() {
		writeRepository.save(hymn(90014, "Segundo", verse("z")));
		long hymnsWithFirst = writeRepository.countHymns();
		long blocksWithFirst = writeRepository.countBlocks();

		writeRepository.save(hymn(90013, "Contagem", verse("a"), chorus("c")));

		assertThat(writeRepository.findAllNumbers()).contains(90013, 90014).isSorted();
		assertThat(writeRepository.countHymns()).isEqualTo(hymnsWithFirst + 1);
		assertThat(writeRepository.countBlocks()).isEqualTo(blocksWithFirst + 2);
	}
}
