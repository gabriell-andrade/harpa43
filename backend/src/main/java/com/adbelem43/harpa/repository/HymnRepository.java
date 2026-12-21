package com.adbelem43.harpa.repository;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;

@Repository
public class HymnRepository {

	private static final String QUERY = """
			select h.number, h.title, b.type, b.lines
			from hymn h
			left join hymn_block b on b.hymn_id = h.id
			where h.number = :number
			order by b.position
			""";

	private final JdbcClient jdbcClient;

	public HymnRepository(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	public Optional<Hymn> findByNumber(int number) {
		List<Row> rows = jdbcClient.sql(QUERY)
				.param("number", number)
				.query(HymnRepository::mapRow)
				.list();
		if (rows.isEmpty()) {
			return Optional.empty();
		}
		List<HymnBlock> blocks = new ArrayList<>();
		for (Row row : rows) {
			if (row.block() != null) {
				blocks.add(row.block());
			}
		}
		Row first = rows.get(0);
		return Optional.of(new Hymn(first.number(), first.title(), blocks));
	}

	private static Row mapRow(ResultSet rs, int rowNum) throws SQLException {
		String type = rs.getString("type");
		HymnBlock block = null;
		if (type != null) {
			Array array = rs.getArray("lines");
			String[] lines = (String[]) array.getArray();
			block = new HymnBlock(BlockType.valueOf(type), Arrays.asList(lines));
		}
		return new Row(rs.getInt("number"), rs.getString("title"), block);
	}

	private record Row(int number, String title, HymnBlock block) {
	}
}
