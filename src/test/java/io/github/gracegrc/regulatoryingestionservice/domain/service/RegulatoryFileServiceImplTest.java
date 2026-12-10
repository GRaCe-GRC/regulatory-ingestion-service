package io.github.gracegrc.regulatoryingestionservice.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.IngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegulatoryFileServiceImplTest {

	private static final UUID FRAMEWORK_ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final UUID ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final Instant STORED_AT = Instant.parse("2026-12-09T10:15:30Z");

	private static final Instant INGESTED_AT = Instant.parse("2026-12-09T10:15:31Z");

	private static final LocalDate PUBLISHED = LocalDate.parse("2024-07-09");

	private static final String SHA256 = "a".repeat(64);

	private static final String OBJECT_KEY = "files/" + ID + "/" + SHA256 + ".pdf";

	private static final RegulatoryApiFileResponseDto API_FILE = new RegulatoryApiFileResponseDto(ID, FRAMEWORK_ID,
			"CRR consolidated text", "https://eur-lex.europa.eu/crr", "2024-07", PUBLISHED,
			RegulatoryApiIngestionStatus.INGESTED, OBJECT_KEY, "application/pdf", 590L, SHA256, "crr.pdf", "UPLOAD",
			STORED_AT, "expert", INGESTED_AT, CREATED_AT, "admin-console");

	private static final RegulatoryFileResponseDto FILE = new RegulatoryFileResponseDto(ID, FRAMEWORK_ID,
			"CRR consolidated text", "https://eur-lex.europa.eu/crr", "2024-07", PUBLISHED, IngestionStatus.INGESTED,
			OBJECT_KEY, "application/pdf", 590L, SHA256, "crr.pdf", "UPLOAD", STORED_AT, "expert", INGESTED_AT,
			CREATED_AT, "admin-console");

	@Mock
	private RegulatoryApiService regulatoryApiService;

	@InjectMocks
	private RegulatoryFileServiceImpl regulatoryFileService;

	@Test
	void createSendsTheMappedRequestWithTheCreatorAndReturnsTheId() {
		given(regulatoryApiService.createFile(new RegulatoryApiFileRequestDto(FRAMEWORK_ID, "CRR consolidated text",
				"https://eur-lex.europa.eu/crr", "2024-07", PUBLISHED, "admin-console")))
			.willReturn(ID);

		assertThat(regulatoryFileService.create(new RegulatoryFileRequestDto(FRAMEWORK_ID, "CRR consolidated text",
				"https://eur-lex.europa.eu/crr", "2024-07", PUBLISHED, "admin-console")))
			.isEqualTo(ID);
	}

	@Test
	void findAllPassesTheFrameworkAndMapsTheList() {
		given(regulatoryApiService.findAllFiles(FRAMEWORK_ID)).willReturn(List.of(API_FILE));

		assertThat(regulatoryFileService.findAll(FRAMEWORK_ID)).containsExactly(FILE);
	}

	@Test
	void findByIdMapsEveryFieldOfTheFileFromTheRegulatoryApi() {
		given(regulatoryApiService.findFileById(ID)).willReturn(API_FILE);

		assertThat(regulatoryFileService.findById(ID)).isEqualTo(FILE);
	}

}
