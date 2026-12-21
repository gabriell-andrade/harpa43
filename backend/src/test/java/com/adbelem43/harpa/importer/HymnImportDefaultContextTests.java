package com.adbelem43.harpa.importer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

import com.adbelem43.harpa.TestcontainersConfiguration;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class HymnImportDefaultContextTests {

	@Autowired
	private ApplicationContext context;

	@Test
	void defaultContextHasNoImporterRunner() {
		assertThat(context.getBeansOfType(HymnImportRunner.class)).isEmpty();
		assertThat(context.getBeansOfType(ImportExit.class)).isEmpty();
	}

	@Test
	void importServiceIsAvailableButInert() {
		assertThat(context.getBeansOfType(HymnImportService.class)).hasSize(1);
	}
}
