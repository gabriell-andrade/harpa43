package com.adbelem43.harpa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.adbelem43.harpa.HymnFixtures;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.repository.HymnRepository;

class HymnServiceTests {

	private final HymnRepository repository = mock(HymnRepository.class);
	private final HymnService service = new HymnService(repository);

	@Test
	void returnsHymnWhenFound() {
		Hymn hymn = HymnFixtures.hymn7();
		when(repository.findByNumber(7)).thenReturn(Optional.of(hymn));

		assertThat(service.findByNumber(7)).isEqualTo(hymn);
	}

	@Test
	void throwsNotFoundWhenMissing() {
		when(repository.findByNumber(9999)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.findByNumber(9999))
				.isInstanceOf(HymnNotFoundException.class)
				.satisfies(ex -> assertThat(((HymnNotFoundException) ex).getNumber()).isEqualTo(9999));
	}

	@Test
	void throwsInvalidForZeroWithoutHittingRepository() {
		assertThatThrownBy(() -> service.findByNumber(0))
				.isInstanceOf(InvalidHymnNumberException.class);
		verifyNoInteractions(repository);
	}

	@Test
	void throwsInvalidForNegativeWithoutHittingRepository() {
		assertThatThrownBy(() -> service.findByNumber(-1))
				.isInstanceOf(InvalidHymnNumberException.class)
				.satisfies(ex -> assertThat(((InvalidHymnNumberException) ex).getReceived()).isEqualTo("-1"));
		verifyNoInteractions(repository);
	}
}
