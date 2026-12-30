package com.adbelem43.harpa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;
import com.adbelem43.harpa.repository.HymnWriteRepository;

/** Testes de QA da feature 002: API ponta a ponta contra o banco com as migrations e hinos fictícios. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HymnApiQaTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private HymnWriteRepository writeRepository;

	@BeforeEach
	void insertFictitiousHymns() {
		writeRepository.save(HymnFixtures.hymn7());
		writeRepository.save(HymnFixtures.hymn467());
	}

	private void assertFullHymn(Hymn expected) throws Exception {
		var result = mockMvc.perform(get("/hinos/" + expected.number()))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.numero").value(expected.number()))
				.andExpect(jsonPath("$.titulo").value(expected.title()))
				.andExpect(jsonPath("$.blocos.length()").value(expected.blocks().size()));
		List<HymnBlock> blocks = expected.blocks();
		for (int i = 0; i < blocks.size(); i++) {
			String tipo = blocks.get(i).type() == BlockType.CHORUS ? "CORO" : "ESTROFE";
			List<String> lines = blocks.get(i).lines();
			result.andExpect(jsonPath("$.blocos[" + i + "].tipo").value(tipo))
					.andExpect(jsonPath("$.blocos[" + i + "].linhas.length()").value(lines.size()));
			for (int j = 0; j < lines.size(); j++) {
				result.andExpect(jsonPath("$.blocos[" + i + "].linhas[" + j + "]").value(lines.get(j)));
			}
		}
	}

	@Test
	void ca02_hymn7FullContentMatchesFixtures() throws Exception {
		assertFullHymn(HymnFixtures.hymn7());
	}

	@Test
	void ca02_hymn467FullContentMatchesFixtures() throws Exception {
		assertFullHymn(HymnFixtures.hymn467());
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "abc", "7.5", "99999999999", "%20" })
	void ca03_invalidNumberReturns400ProblemJson(String value) throws Exception {
		mockMvc.perform(get("/hinos/" + value))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Número de hino inválido"))
				.andExpect(jsonPath("$.instance").exists());
	}

	@ParameterizedTest
	@ValueSource(strings = { "9999", "2147483647", "8" })
	void ca03_unknownNumberReturns404ProblemJson(String value) throws Exception {
		mockMvc.perform(get("/hinos/" + value))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Hino não encontrado"))
				.andExpect(jsonPath("$.detail").value("Não existe hino com o número " + value + "."));
	}
}
