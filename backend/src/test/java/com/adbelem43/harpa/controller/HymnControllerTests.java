package com.adbelem43.harpa.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.adbelem43.harpa.HymnFixtures;
import com.adbelem43.harpa.service.HymnNotFoundException;
import com.adbelem43.harpa.service.HymnService;
import com.adbelem43.harpa.service.InvalidHymnNumberException;

@WebMvcTest(HymnController.class)
class HymnControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private HymnService service;

	@Test
	void returnsHymnWithBlocksInOrder() throws Exception {
		when(service.findByNumber(7)).thenReturn(HymnFixtures.hymn7());

		mockMvc.perform(get("/hinos/7"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.numero").value(7))
				.andExpect(jsonPath("$.titulo").value(HymnFixtures.hymn7().title()))
				.andExpect(jsonPath("$.blocos.length()").value(8))
				.andExpect(jsonPath("$.blocos[0].tipo").value("ESTROFE"))
				.andExpect(jsonPath("$.blocos[1].tipo").value("CORO"))
				.andExpect(jsonPath("$.blocos[2].tipo").value("ESTROFE"))
				.andExpect(jsonPath("$.blocos[7].tipo").value("CORO"))
				.andExpect(jsonPath("$.blocos[0].linhas[0]").value(HymnFixtures.hymn7().blocks().get(0).lines().get(0)))
				.andExpect(jsonPath("$.blocos[1].linhas[0]").value(HymnFixtures.hymn7().blocks().get(1).lines().get(0)));
	}

	@Test
	void returns404ForUnknownHymn() throws Exception {
		when(service.findByNumber(9999)).thenThrow(new HymnNotFoundException(9999));

		mockMvc.perform(get("/hinos/9999"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Hino não encontrado"))
				.andExpect(jsonPath("$.detail").value("Não existe hino com o número 9999."))
				.andExpect(jsonPath("$.instance").value("/hinos/9999"));
	}

	@ParameterizedTest
	@CsvSource({ "0", "-1" })
	void returns400ForNonPositiveNumber(String value) throws Exception {
		when(service.findByNumber(anyInt())).thenThrow(new InvalidHymnNumberException(value));

		mockMvc.perform(get("/hinos/" + value))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Número de hino inválido"))
				.andExpect(jsonPath("$.detail")
						.value("O número do hino deve ser um inteiro positivo. Recebido: " + value + "."))
				.andExpect(jsonPath("$.instance").value("/hinos/" + value));
	}

	@ParameterizedTest
	@CsvSource({ "abc", "7.5", "99999999999" })
	void returns400ForNonIntegerNumber(String value) throws Exception {
		mockMvc.perform(get("/hinos/" + value))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Número de hino inválido"))
				.andExpect(jsonPath("$.detail")
						.value("O número do hino deve ser um inteiro positivo. Recebido: " + value + "."))
				.andExpect(jsonPath("$.instance").value("/hinos/" + value));
	}

	@Test
	void keepsSpringStatusForUnknownResource() throws Exception {
		mockMvc.perform(get("/favicon.ico"))
				.andExpect(status().isNotFound());
	}

	@Test
	void keepsSpringStatusForUnsupportedMethod() throws Exception {
		mockMvc.perform(post("/hinos/7"))
				.andExpect(status().isMethodNotAllowed());
	}

	@Test
	void returnsGeneric500WithoutInternalDetails() throws Exception {
		when(service.findByNumber(7)).thenThrow(new IllegalStateException("segredo interno"));

		mockMvc.perform(get("/hinos/7"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.title").value("Erro interno"))
				.andExpect(jsonPath("$.detail").value("Ocorreu um erro inesperado. Tente novamente."))
				.andExpect(jsonPath("$.instance").value("/hinos/7"))
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("segredo"))));
	}
}
