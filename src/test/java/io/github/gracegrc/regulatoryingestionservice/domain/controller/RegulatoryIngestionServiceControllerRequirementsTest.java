package io.github.gracegrc.regulatoryingestionservice.domain.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.ReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.UnknownReviewStatusException;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryAuthorityService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFileContentService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFileService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFrameworkService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryRequirementService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

@WebMvcTest(RegulatoryIngestionServiceController.class)
class RegulatoryIngestionServiceControllerRequirementsTest {

	private static final UUID ID = UUID.fromString("e1f2a3b4-c5d6-4e7f-8a9b-0c1d2e3f4a50");

	private static final UUID FILE_ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final UUID PARENT_ID = UUID.fromString("a9b8c7d6-e5f4-4a3b-9c2d-1e0f9a8b7c60");

	private static final String CREATE_BODY = "{\"fileId\":\"" + FILE_ID + "\",\"parentRequirementId\":\"" + PARENT_ID
			+ "\",\"provisionRef\":\"164.308(a)(4)(i)\",\"createdBy\":\"admin-console\"}";

	private static final RegulatoryRequirementResponseDto REQUIREMENT = new RegulatoryRequirementResponseDto(ID,
			FILE_ID, PARENT_ID, "164.308(a)(4)(i)", null, null, ReviewStatus.REJECTED, "expert",
			Instant.parse("2026-10-02T09:00:00Z"), "Too broad", Instant.parse("2026-10-01T10:15:30Z"),
			"admin-console");

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private RegulatoryAuthorityService regulatoryAuthorityService;

	@MockitoBean
	private RegulatoryFrameworkService regulatoryFrameworkService;

	@MockitoBean
	private RegulatoryFileService regulatoryFileService;

	@MockitoBean
	private RegulatoryFileContentService regulatoryFileContentService;

	@MockitoBean
	private RegulatoryRequirementService regulatoryRequirementService;

	private static HttpClientErrorException clientError(HttpStatus status, String problem) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
		return HttpClientErrorException.create(status, status.getReasonPhrase(), headers,
				problem.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
	}

	@Test
	void postCreatesTheRequirementAndReturnsAnEmptyBody() {
		given(regulatoryRequirementService.create(new RegulatoryRequirementRequestDto(FILE_ID, PARENT_ID,
				"164.308(a)(4)(i)", null, null, null, "admin-console")))
			.willReturn(ID);

		assertThat(mvc.post().uri("/api/v1/requirements").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.hasStatus(HttpStatus.CREATED)
			.hasHeader("Location", "http://localhost/api/v1/requirements/" + ID)
			.body()
			.isEmpty();
	}

	@Test
	void postWithAStatusPassesIt() {
		given(regulatoryRequirementService.create(new RegulatoryRequirementRequestDto(FILE_ID, PARENT_ID,
				"164.308(a)(4)(i)", null, null, ReviewStatus.PENDING, "admin-console")))
			.willReturn(ID);

		assertThat(mvc.post()
			.uri("/api/v1/requirements")
			.contentType(MediaType.APPLICATION_JSON)
			.content(CREATE_BODY.replace("\"createdBy\"", "\"status\":\"PENDING\",\"createdBy\"")))
			.hasStatus(HttpStatus.CREATED);
	}

	@Test
	void postWithAnInvalidStatusReturnsBadRequestWithTheStatusError() {
		assertThat(mvc.post()
			.uri("/api/v1/requirements")
			.contentType(MediaType.APPLICATION_JSON)
			.content(CREATE_BODY.replace("\"createdBy\"", "\"status\":\"MAYBE\",\"createdBy\"")))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"status\":\"must be one of PENDING, APPROVED, REJECTED\"}}");
		then(regulatoryRequirementService).shouldHaveNoInteractions();
	}

	@Test
	void postWithTheUnknownStatusReturnsBadRequestWithTheStatusError() {
		given(regulatoryRequirementService.create(any())).willThrow(new UnknownReviewStatusException("status"));

		assertThat(mvc.post()
			.uri("/api/v1/requirements")
			.contentType(MediaType.APPLICATION_JSON)
			.content(CREATE_BODY.replace("\"createdBy\"", "\"status\":\"UNKNOWN\",\"createdBy\"")))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"status\":\"must be one of PENDING, APPROVED, REJECTED\"}}");
	}

	@Test
	void postWithInvalidFieldsReturnsBadRequestWithoutCallingTheRegulatoryApi() {
		assertThat(mvc.post()
			.uri("/api/v1/requirements")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"provisionRef\":\" \",\"heading\":\"" + "x".repeat(256) + "\",\"createdBy\":\"admin-console\"}"))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"fileId\":\"must not be null\","
					+ "\"provisionRef\":\"must not be blank\",\"heading\":\"size must be between 0 and 255\"}}");
		then(regulatoryRequirementService).shouldHaveNoInteractions();
	}

	@Test
	void postWithADuplicateProvisionRefReturnsTheConflictUnchanged() {
		String problem = "{\"title\":\"Conflict\",\"status\":409,\"detail\":\"A requirement with provision reference "
				+ "'164.308(a)(4)(i)' already exists in file " + FILE_ID + "\"}";
		given(regulatoryRequirementService.create(any())).willThrow(clientError(HttpStatus.CONFLICT, problem));

		assertThat(mvc.post().uri("/api/v1/requirements").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.hasStatus(HttpStatus.CONFLICT)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyText()
			.isEqualTo(problem);
	}

	@Test
	void postWithAParentInAnotherFileReturnsTheBadRequestUnchanged() {
		String problem = "{\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Parent requirement " + PARENT_ID
				+ " is not in file " + FILE_ID + "\"}";
		given(regulatoryRequirementService.create(any())).willThrow(clientError(HttpStatus.BAD_REQUEST, problem));

		assertThat(mvc.post().uri("/api/v1/requirements").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.bodyText()
			.isEqualTo(problem);
	}

	@Test
	void postWhenTheRegulatoryApiReturnsNoLocationReturnsBadGateway() {
		given(regulatoryRequirementService.create(any())).willThrow(
				new RestClientException("The Regulatory API did not return the location of the new requirement"));

		assertThat(mvc.post().uri("/api/v1/requirements").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
			.hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":502,"
					+ "\"detail\":\"The Regulatory API did not return the location of the new requirement\"}");
	}

	@Test
	void getReturnsTheList() {
		given(regulatoryRequirementService.findAll(null, null, null)).willReturn(List.of(REQUIREMENT));

		assertThat(mvc.get().uri("/api/v1/requirements")).hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("[{\"id\":\"" + ID + "\",\"provisionRef\":\"164.308(a)(4)(i)\"}]");
	}

	@Test
	void getWithAFileIdAndAParentIdPassesBothFilters() {
		given(regulatoryRequirementService.findAll(FILE_ID, PARENT_ID, null)).willReturn(List.of(REQUIREMENT));

		assertThat(mvc.get()
			.uri("/api/v1/requirements")
			.param("fileId", FILE_ID.toString())
			.param("parentId", PARENT_ID.toString())).hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("[{\"id\":\"" + ID + "\",\"parentRequirementId\":\"" + PARENT_ID + "\"}]");
	}

	@Test
	void getWithAStatusPassesItWithTheOtherFilters() {
		given(regulatoryRequirementService.findAll(FILE_ID, null, ReviewStatus.REJECTED)).willReturn(List.of(REQUIREMENT));

		assertThat(mvc.get().uri("/api/v1/requirements").param("fileId", FILE_ID.toString()).param("status", "REJECTED"))
			.hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("[{\"id\":\"" + ID + "\",\"status\":\"REJECTED\"}]");
	}

	@Test
	void getWithAnInvalidStatusReturnsBadRequestWithTheStatusError() {
		assertThat(mvc.get().uri("/api/v1/requirements").param("status", "MAYBE")).hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"status\":\"must be one of PENDING, APPROVED, REJECTED\"}}");
		then(regulatoryRequirementService).shouldHaveNoInteractions();
	}

	@Test
	void getWithTheUnknownStatusReturnsBadRequestWithTheStatusError() {
		given(regulatoryRequirementService.findAll(null, null, ReviewStatus.UNKNOWN))
			.willThrow(new UnknownReviewStatusException("status"));

		assertThat(mvc.get().uri("/api/v1/requirements").param("status", "UNKNOWN")).hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"status\":\"must be one of PENDING, APPROVED, REJECTED\"}}");
	}

	@Test
	void getWithAMalformedParentIdReturnsBadRequest() {
		assertThat(mvc.get().uri("/api/v1/requirements").param("parentId", "not-a-uuid"))
			.hasStatus(HttpStatus.BAD_REQUEST);
		then(regulatoryRequirementService).shouldHaveNoInteractions();
	}

	@Test
	void getByIdReturnsTheRequirement() {
		given(regulatoryRequirementService.findById(ID)).willReturn(REQUIREMENT);

		assertThat(mvc.get().uri("/api/v1/requirements/{id}", ID)).hasStatusOk()
			.bodyJson()
			.isLenientlyEqualTo("{\"id\":\"" + ID + "\",\"fileId\":\"" + FILE_ID
					+ "\",\"status\":\"REJECTED\",\"reviewedBy\":\"expert\",\"reviewedAt\":\"2026-10-02T09:00:00Z\","
					+ "\"reviewComment\":\"Too broad\",\"createdAt\":\"2026-10-01T10:15:30Z\","
					+ "\"createdBy\":\"admin-console\"}");
	}

	@Test
	void deleteReturnsNoContent() {
		assertThat(mvc.delete().uri("/api/v1/requirements/{id}", ID)).hasStatus(HttpStatus.NO_CONTENT)
			.body()
			.isEmpty();
		then(regulatoryRequirementService).should().delete(ID);
	}

	@Test
	void deleteOfARequirementWithChildrenReturnsTheConflictUnchanged() {
		String problem = "{\"title\":\"Conflict\",\"status\":409,\"detail\":\"Requirement " + ID
				+ " has child requirements. Delete them first.\"}";
		willThrow(clientError(HttpStatus.CONFLICT, problem)).given(regulatoryRequirementService).delete(ID);

		assertThat(mvc.delete().uri("/api/v1/requirements/{id}", ID)).hasStatus(HttpStatus.CONFLICT)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyText()
			.isEqualTo(problem);
	}

}
