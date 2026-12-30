package com.adbelem43.harpa.repository;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;

/**
 * Escrita de hinos, usada só pelo importador (a API continua só leitura, via {@link HymnRepository}).
 * Deve ser chamada dentro de uma transação.
 */
@Repository
public class HymnWriteRepository {

	private final JdbcClient jdbcClient;

	public HymnWriteRepository(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	/** Grava o hino: upsert pelo número (preserva o id) e troca todos os blocos, com posições 1..n. */
	public void save(Hymn hymn) {
		long id = jdbcClient.sql("""
				insert into hymn (number, title) values (:number, :title)
				on conflict (number) do update set title = excluded.title
				returning id
				""")
				.param("number", hymn.number())
				.param("title", hymn.title())
				.query(Long.class)
				.single();

		jdbcClient.sql("delete from hymn_block where hymn_id = :id").param("id", id).update();

		int position = 1;
		for (HymnBlock block : hymn.blocks()) {
			jdbcClient.sql("""
					insert into hymn_block (hymn_id, position, type, lines)
					values (:id, :position, :type, cast(:lines as text[]))
					""")
					.param("id", id)
					.param("position", position++)
					.param("type", block.type().name())
					.param("lines", toArrayLiteral(block.lines()))
					.update();
		}
	}

	/**
	 * Remove os hinos cujo número não está na lista (os blocos saem junto) e devolve os números removidos.
	 * A lista vazia é recusada, para nunca apagar o hinário inteiro.
	 */
	public List<Integer> deleteAllExcept(Collection<Integer> numbers) {
		if (numbers.isEmpty()) {
		    throw new IllegalArgumentException("lista de hinos a manter vazia");
		}
		String keep = numbers.stream().map(String::valueOf).collect(Collectors.joining(",", "{", "}"));
		return jdbcClient.sql("delete from hymn where not (number = any(cast(:keep as integer[]))) returning number")
				.param("keep", keep)
				.query(Integer.class)
				.list()
				.stream()
				.sorted()
				.toList();
	}

	public long countHymns() {
		return jdbcClient.sql("select count(*) from hymn").query(Long.class).single();
	}

	public long countBlocks() {
		return jdbcClient.sql("select count(*) from hymn_block").query(Long.class).single();
	}

	/** Literal de array do Postgres, com cada elemento entre aspas e escapes de barra e aspas. */
	static String toArrayLiteral(List<String> lines) {
		StringBuilder sb = new StringBuilder("{");
		for (int i = 0; i < lines.size(); i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append('"').append(lines.get(i).replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
		}
		return sb.append('}').toString();
	}
}
