package io.github.gracegrc.regulatoryingestionservice.service.regulatory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import io.github.gracegrc.regulatoryingestionservice.boot.client.RegulatoryApiClient;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiAuthorityRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiAuthorityResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFrameworkResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiReviewStatus;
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
class RegulatoryApiServiceImplTest {

	private static final UUID ID = UUID.fromString("3f2c1a9e-7d4b-4e8a-9c1f-2b6d5e8a7c40");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final RegulatoryApiAuthorityResponseDto API_AUTHORITY = new RegulatoryApiAuthorityResponseDto(ID,
			"EBA", "EU", CREATED_AT, true, "admin-console");

	private static final UUID FRAMEWORK_ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final RegulatoryApiFrameworkResponseDto API_FRAMEWORK = new RegulatoryApiFrameworkResponseDto(
			FRAMEWORK_ID, ID, "Capital Requirements Regulation", "CRR", null, true, CREATED_AT, "admin-console");

	private static final UUID FILE_ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final LocalDate PUBLISHED = LocalDate.parse("2024-07-09");

	private static final RegulatoryApiFileResponseDto API_FILE = new RegulatoryApiFileResponseDto(FILE_ID,
			FRAMEWORK_ID, "CRR consolidated text", null, "2024-07", PUBLISHED, RegulatoryApiIngestionStatus.AWAITING_CONTENT, null,
			null, null, null, null, null, null, null, null, CREATED_AT, "admin-console");

	private static final UUID REQUIREMENT_ID = UUID.fromString("e1f2a3b4-c5d6-4e7f-8a9b-0c1d2e3f4a50");

	private static final UUID PARENT_ID = UUID.fromString("a9b8c7d6-e5f4-4a3b-9c2d-1e0f9a8b7c60");

	private static final RegulatoryApiRequirementResponseDto API_REQUIREMENT = new RegulatoryApiRequirementResponseDto(
			REQUIREMENT_ID, FILE_ID, PARENT_ID, "164.308(a)(4)(i)", null, "Text", RegulatoryApiReviewStatus.APPROVED,
			null, null, null, CREATED_AT, "admin-console");

	@Mock
	private RegulatoryApiClient regulatoryApiClient;

	@InjectMocks
	private RegulatoryApiServiceImpl regulatoryApiService;

	@Test
	void createAuthorityDelegatesToTheClient() {
		RegulatoryApiAuthorityRequestDto request = new RegulatoryApiAuthorityRequestDto("EBA", "EU", "admin-console");
		given(regulatoryApiClient.createAuthority(request)).willReturn(ID);

		assertThat(regulatoryApiService.createAuthority(request)).isEqualTo(ID);
	}

	@Test
	void findAllAuthoritiesReturnsTheClientList() {
		given(regulatoryApiClient.findAllAuthorities()).willReturn(List.of(API_AUTHORITY));

		assertThat(regulatoryApiService.findAllAuthorities()).containsExactly(API_AUTHORITY);
	}

	@Test
	void findAuthorityByIdReturnsTheClientAuthority() {
		given(regulatoryApiClient.findAuthorityById(ID)).willReturn(API_AUTHORITY);

		assertThat(regulatoryApiService.findAuthorityById(ID)).isSameAs(API_AUTHORITY);
	}

	@Test
	void deleteAuthorityDelegatesToTheClient() {
		regulatoryApiService.deleteAuthority(ID);

		then(regulatoryApiClient).should().deleteAuthority(ID);
	}

	@Test
	void createFrameworkDelegatesToTheClient() {
		RegulatoryApiFrameworkRequestDto request = new RegulatoryApiFrameworkRequestDto(ID,
				"Capital Requirements Regulation", "CRR", null, "admin-console");
		given(regulatoryApiClient.createFramework(request)).willReturn(FRAMEWORK_ID);

		assertThat(regulatoryApiService.createFramework(request)).isEqualTo(FRAMEWORK_ID);
	}

	@Test
	void findAllFrameworksPassesTheAuthorityAndReturnsTheClientList() {
		given(regulatoryApiClient.findAllFrameworks(ID)).willReturn(List.of(API_FRAMEWORK));

		assertThat(regulatoryApiService.findAllFrameworks(ID)).containsExactly(API_FRAMEWORK);
	}

	@Test
	void findFrameworkByIdReturnsTheClientFramework() {
		given(regulatoryApiClient.findFrameworkById(FRAMEWORK_ID)).willReturn(API_FRAMEWORK);

		assertThat(regulatoryApiService.findFrameworkById(FRAMEWORK_ID)).isSameAs(API_FRAMEWORK);
	}

	@Test
	void deleteFrameworkDelegatesToTheClient() {
		regulatoryApiService.deleteFramework(FRAMEWORK_ID);

		then(regulatoryApiClient).should().deleteFramework(FRAMEWORK_ID);
	}

	@Test
	void createFileDelegatesToTheClient() {
		RegulatoryApiFileRequestDto request = new RegulatoryApiFileRequestDto(FRAMEWORK_ID, "CRR consolidated text",
				null, "2024-07", PUBLISHED, "admin-console");
		given(regulatoryApiClient.createFile(request)).willReturn(FILE_ID);

		assertThat(regulatoryApiService.createFile(request)).isEqualTo(FILE_ID);
	}

	@Test
	void findAllFilesPassesTheFrameworkAndReturnsTheClientList() {
		given(regulatoryApiClient.findAllFiles(FRAMEWORK_ID)).willReturn(List.of(API_FILE));

		assertThat(regulatoryApiService.findAllFiles(FRAMEWORK_ID)).containsExactly(API_FILE);
	}

	@Test
	void findFileByIdReturnsTheClientFileUnchanged() {
		given(regulatoryApiClient.findFileById(FILE_ID)).willReturn(API_FILE);

		assertThat(regulatoryApiService.findFileById(FILE_ID)).isSameAs(API_FILE);
	}

	@Test
	void storeFileContentDelegatesToTheClient() {
		RegulatoryApiFileContentRequestDto request = new RegulatoryApiFileContentRequestDto(
				"files/" + FILE_ID + "/" + "a".repeat(64) + ".pdf", "application/pdf", 590L, "a".repeat(64), "crr.pdf",
				"UPLOAD", "admin-console");
		given(regulatoryApiClient.storeFileContent(FILE_ID, request)).willReturn(API_FILE);

		assertThat(regulatoryApiService.storeFileContent(FILE_ID, request)).isSameAs(API_FILE);
	}

	@Test
	void updateFileIngestionStatusDelegatesToTheClient() {
		regulatoryApiService.updateFileIngestionStatus(FILE_ID, RegulatoryApiIngestionStatus.INGESTED);

		then(regulatoryApiClient).should().updateFileIngestionStatus(FILE_ID, RegulatoryApiIngestionStatus.INGESTED);
	}

	@Test
	void deleteFileDelegatesToTheClient() {
		regulatoryApiService.deleteFile(FILE_ID);

		then(regulatoryApiClient).should().deleteFile(FILE_ID);
	}

	@Test
	void createRequirementDelegatesToTheClient() {
		RegulatoryApiRequirementRequestDto request = new RegulatoryApiRequirementRequestDto(FILE_ID, PARENT_ID,
				"164.308(a)(4)(i)", null, "Text", RegulatoryApiReviewStatus.PENDING, "admin-console");
		given(regulatoryApiClient.createRequirement(request)).willReturn(REQUIREMENT_ID);

		assertThat(regulatoryApiService.createRequirement(request)).isEqualTo(REQUIREMENT_ID);
	}

	@Test
	void findAllRequirementsPassesEveryFilterAndReturnsTheClientList() {
		given(regulatoryApiClient.findAllRequirements(FILE_ID, PARENT_ID, RegulatoryApiReviewStatus.APPROVED))
			.willReturn(List.of(API_REQUIREMENT));

		assertThat(regulatoryApiService.findAllRequirements(FILE_ID, PARENT_ID, RegulatoryApiReviewStatus.APPROVED))
			.containsExactly(API_REQUIREMENT);
	}

	@Test
	void findRequirementByIdReturnsTheClientRequirement() {
		given(regulatoryApiClient.findRequirementById(REQUIREMENT_ID)).willReturn(API_REQUIREMENT);

		assertThat(regulatoryApiService.findRequirementById(REQUIREMENT_ID)).isSameAs(API_REQUIREMENT);
	}

	@Test
	void deleteRequirementDelegatesToTheClient() {
		regulatoryApiService.deleteRequirement(REQUIREMENT_ID);

		then(regulatoryApiClient).should().deleteRequirement(REQUIREMENT_ID);
	}

}
