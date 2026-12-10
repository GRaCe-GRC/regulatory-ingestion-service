package io.github.gracegrc.regulatoryingestionservice.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFrameworkResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegulatoryFrameworkServiceImplTest {

	private static final UUID AUTHORITY_ID = UUID.fromString("3f2c1a9e-7d4b-4e8a-9c1f-2b6d5e8a7c40");

	private static final UUID ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final RegulatoryApiFrameworkResponseDto API_FRAMEWORK = new RegulatoryApiFrameworkResponseDto(ID,
			AUTHORITY_ID, "Capital Requirements Regulation", "CRR", "Regulation (EU) No 575/2013", true, CREATED_AT,
			"admin-console");

	private static final RegulatoryFrameworkResponseDto FRAMEWORK = new RegulatoryFrameworkResponseDto(ID,
			AUTHORITY_ID, "Capital Requirements Regulation", "CRR", "Regulation (EU) No 575/2013", true, CREATED_AT,
			"admin-console");

	@Mock
	private RegulatoryApiService regulatoryApiService;

	@InjectMocks
	private RegulatoryFrameworkServiceImpl regulatoryFrameworkService;

	@Test
	void createSendsTheMappedRequestWithTheCreatorAndReturnsTheId() {
		given(regulatoryApiService.createFramework(new RegulatoryApiFrameworkRequestDto(AUTHORITY_ID,
				"Capital Requirements Regulation", "CRR", "Regulation (EU) No 575/2013", "admin-console")))
			.willReturn(ID);

		assertThat(regulatoryFrameworkService.create(new RegulatoryFrameworkRequestDto(AUTHORITY_ID,
				"Capital Requirements Regulation", "CRR", "Regulation (EU) No 575/2013", "admin-console")))
			.isEqualTo(ID);
	}

	@Test
	void findAllPassesTheAuthorityAndMapsTheList() {
		given(regulatoryApiService.findAllFrameworks(AUTHORITY_ID)).willReturn(List.of(API_FRAMEWORK));

		assertThat(regulatoryFrameworkService.findAll(AUTHORITY_ID)).containsExactly(FRAMEWORK);
	}

	@Test
	void findAllWithoutAnAuthorityPassesNull() {
		given(regulatoryApiService.findAllFrameworks(null)).willReturn(List.of(API_FRAMEWORK));

		assertThat(regulatoryFrameworkService.findAll(null)).containsExactly(FRAMEWORK);
	}

	@Test
	void findByIdMapsTheFrameworkFromTheRegulatoryApi() {
		given(regulatoryApiService.findFrameworkById(ID)).willReturn(API_FRAMEWORK);

		assertThat(regulatoryFrameworkService.findById(ID)).isEqualTo(FRAMEWORK);
	}

	@Test
	void deleteAsksTheRegulatoryApiToDeleteIt() {
		regulatoryFrameworkService.delete(ID);

		then(regulatoryApiService).should().deleteFramework(ID);
	}

}
