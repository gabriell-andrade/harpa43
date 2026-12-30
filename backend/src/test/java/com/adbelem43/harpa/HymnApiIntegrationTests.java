package com.adbelem43.harpa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.adbelem43.harpa.repository.HymnWriteRepository;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HymnApiIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private HymnWriteRepository writeRepository;

	@BeforeEach
	void insertFictitiousHymn() {
		writeRepository.save(HymnFixtures.hymn7());
	}

	@Test
	void returnsHymn7WithEightAlternatingBlocks() throws Exception {
		mockMvc.perform(get("/hinos/7"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.numero").value(7))
				.andExpect(jsonPath("$.titulo").value(HymnFixtures.hymn7().title()))
				.andExpect(jsonPath("$.blocos.length()").value(8))
				.andExpect(jsonPath("$.blocos[0].tipo").value("ESTROFE"))
				.andExpect(jsonPath("$.blocos[1].tipo").value("CORO"))
				.andExpect(jsonPath("$.blocos[2].tipo").value("ESTROFE"))
				.andExpect(jsonPath("$.blocos[3].tipo").value("CORO"))
				.andExpect(jsonPath("$.blocos[4].tipo").value("ESTROFE"))
				.andExpect(jsonPath("$.blocos[5].tipo").value("CORO"))
				.andExpect(jsonPath("$.blocos[6].tipo").value("ESTROFE"))
				.andExpect(jsonPath("$.blocos[7].tipo").value("CORO"));
	}

	@Test
	void returns404ForUnknownHymn() throws Exception {
		mockMvc.perform(get("/hinos/9999"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Hino não encontrado"))
				.andExpect(jsonPath("$.detail").value("Não existe hino com o número 9999."))
				.andExpect(jsonPath("$.instance").value("/hinos/9999"));
	}

	@Test
	void returns400ForNonNumeric() throws Exception {
		mockMvc.perform(get("/hinos/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Número de hino inválido"))
				.andExpect(jsonPath("$.detail")
						.value("O número do hino deve ser um inteiro positivo. Recebido: abc."));
	}
}
