package io.github.gracegrc.regulatoryingestionservice.domain.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.IngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RegulatoryFileMapperTest {

	private static final UUID ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final UUID FRAMEWORK_ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final LocalDate PUBLISHED = LocalDate.parse("2024-07-09");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final Instant STORED_AT = Instant.parse("2026-12-09T10:15:30Z");

	private static final Instant INGESTED_AT = Instant.parse("2026-12-09T10:15:31Z");

	private static final String SHA256 = "a".repeat(64);

	private static final String OBJECT_KEY = "files/" + ID + "/" + SHA256 + ".pdf";

	private static final RegulatoryApiFileResponseDto STORED_FILE = new RegulatoryApiFileResponseDto(ID,
			FRAMEWORK_ID, "CRR consolidated text", "https://example.org/crr.pdf", "2024-07", PUBLISHED,
			RegulatoryApiIngestionStatus.INGESTED, OBJECT_KEY, "application/pdf", 1234L, SHA256, "crr.pdf", "UPLOAD", STORED_AT,
			"admin-console", INGESTED_AT, CREATED_AT, "admin-console");

	@Test
	void toRegulatoryApiRequestCopiesEveryField() {
		RegulatoryApiFileRequestDto request = RegulatoryFileMapper.toRegulatoryApiRequest(new RegulatoryFileRequestDto(
				FRAMEWORK_ID, "CRR consolidated text", "https://example.org/crr.pdf", "2024-07", PUBLISHED,
				"admin-console"));

		assertThat(request).isEqualTo(new RegulatoryApiFileRequestDto(FRAMEWORK_ID, "CRR consolidated text",
				"https://example.org/crr.pdf", "2024-07", PUBLISHED, "admin-console"));
	}

	@Test
	void toResponseDtoCopiesEveryField() {
		RegulatoryFileResponseDto response = RegulatoryFileMapper.toResponseDto(STORED_FILE);

		assertThat(response).isEqualTo(new RegulatoryFileResponseDto(ID, FRAMEWORK_ID, "CRR consolidated text",
				"https://example.org/crr.pdf", "2024-07", PUBLISHED, IngestionStatus.INGESTED, OBJECT_KEY,
				"application/pdf", 1234L, SHA256, "crr.pdf", "UPLOAD", STORED_AT, "admin-console", INGESTED_AT,
				CREATED_AT, "admin-console"));
	}

	@Test
	void toIngestionStatusMapsEveryRegulatoryApiStatusByName() {
		for (RegulatoryApiIngestionStatus status : RegulatoryApiIngestionStatus.values()) {
			assertThat(RegulatoryFileMapper.toIngestionStatus(status)).hasToString(status.name());
		}
	}

	@Test
	void toIngestionStatusKeepsAMissingStatusMissing() {
		assertThat(RegulatoryFileMapper.toIngestionStatus(null)).isNull();
	}

	@Test
	void toContentResponseDtoTakesTheStorageFieldsAndTheContent() {
		InputStream content = new ByteArrayInputStream(new byte[] { 1 });

		RegulatoryFileContentResponseDto response = RegulatoryFileMapper.toContentResponseDto(STORED_FILE, content);

		assertThat(response)
			.isEqualTo(new RegulatoryFileContentResponseDto(content, "application/pdf", 1234L, SHA256, "crr.pdf"));
	}

}
