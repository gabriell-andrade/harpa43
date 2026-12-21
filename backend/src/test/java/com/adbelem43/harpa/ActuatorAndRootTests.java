package com.adbelem43.harpa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorAndRootTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void healthIsUp() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void discoveryPageIsNotFound() throws Exception {
		mockMvc.perform(get("/actuator")).andExpect(status().isNotFound());
	}

	@Test
	void infoIsNotFound() throws Exception {
		mockMvc.perform(get("/actuator/info")).andExpect(status().isNotFound());
	}

	@Test
	void envIsNotFound() throws Exception {
		mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
	}

	@Test
	void beansIsNotFound() throws Exception {
		mockMvc.perform(get("/actuator/beans")).andExpect(status().isNotFound());
	}

	@Test
	void rootIsNotFound() throws Exception {
		mockMvc.perform(get("/")).andExpect(status().isNotFound());
	}

	@Test
	void oldStaticFilesAreNotFound() throws Exception {
		mockMvc.perform(get("/index.html")).andExpect(status().isNotFound());
		mockMvc.perform(get("/script.js")).andExpect(status().isNotFound());
		mockMvc.perform(get("/style.css")).andExpect(status().isNotFound());
	}
}
