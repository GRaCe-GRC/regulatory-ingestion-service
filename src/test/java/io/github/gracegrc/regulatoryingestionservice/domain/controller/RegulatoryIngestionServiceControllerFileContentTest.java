package io.github.gracegrc.regulatoryingestionservice.domain.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.EmptyFileException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasNoContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileNotAnnouncedException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileTooLargeException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.NotAPdfException;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryAuthorityService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFileContentService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFileService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFrameworkService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryRequirementService;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.S3RegulatoryFilesStorageException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import software.amazon.awssdk.core.exception.SdkClientException;

@WebMvcTest(RegulatoryIngestionServiceController.class)
class RegulatoryIngestionServiceControllerFileContentTest {

	private static final UUID ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final byte[] PDF = "%PDF-1.4\nregulation\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

	private static final String SHA256 = "b2afb475952990a9b62d9fc2969c9c67255463c5303ab993c8a9ad1ae6194622";

	private static final MockMultipartFile FILE = new MockMultipartFile("file", "crr.pdf", "application/pdf", PDF);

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

	private MockMvcTester.MockMultipartMvcRequestBuilder upload() {
		return mvc.post()
			.uri("/api/v1/files/{id}/content", ID)
			.multipart()
			.file(FILE)
			.param("storedBy", "admin-console");
	}

	@Test
	void postStoresTheContentAndReturnsTheLocationOfTheContent() throws Exception {
		given(regulatoryFileContentService.storeContent(eq(ID), any())).willReturn(true);

		assertThat(upload()).hasStatus(HttpStatus.CREATED)
			.hasHeader("Location", "http://localhost/api/v1/files/" + ID + "/content")
			.body()
			.isEmpty();
		ArgumentCaptor<RegulatoryFileContentRequestDto> request = ArgumentCaptor
			.forClass(RegulatoryFileContentRequestDto.class);
		then(regulatoryFileContentService).should().storeContent(eq(ID), request.capture());
		assertThat(request.getValue().storedBy()).isEqualTo("admin-console");
		assertThat(request.getValue().file().getOriginalFilename()).isEqualTo("crr.pdf");
		assertThat(request.getValue().file().getContentType()).isEqualTo("application/pdf");
		assertThat(request.getValue().file().getBytes()).isEqualTo(PDF);
	}

	@Test
	void postOfTheStoredContentReturnsNoContent() {
		given(regulatoryFileContentService.storeContent(eq(ID), any())).willReturn(false);

		assertThat(upload()).hasStatus(HttpStatus.NO_CONTENT).body().isEmpty();
	}

	@Test
	void postWithoutFileAndStoredByReturnsBadRequestWithoutCallingTheService() {
		assertThat(mvc.post().uri("/api/v1/files/{id}/content", ID).multipart()).hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"file\":\"must not be null\","
					+ "\"storedBy\":\"must not be blank\"}}");
		then(regulatoryFileContentService).shouldHaveNoInteractions();
	}

	@Test
	void postWithATooLongStoredByReturnsBadRequest() {
		assertThat(mvc.post()
			.uri("/api/v1/files/{id}/content", ID)
			.multipart()
			.file(FILE)
			.param("storedBy", "x".repeat(256))).hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.isLenientlyEqualTo("{\"errors\":{\"storedBy\":\"size must be between 0 and 255\"}}");
	}

	@Test
	void postOfAnEmptyFileReturnsBadRequestForTheFile() {
		given(regulatoryFileContentService.storeContent(eq(ID), any())).willThrow(new EmptyFileException());

		assertThat(upload()).hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":400,\"errors\":{\"file\":\"must not be empty\"}}");
	}

	@Test
	void postWithoutAMultipartBodyReturnsUnsupportedMediaType() {
		assertThat(mvc.post()
			.uri("/api/v1/files/{id}/content", ID)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}")).hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
		then(regulatoryFileContentService).shouldHaveNoInteractions();
	}

	@Test
	void postForAnUnknownFileReturnsTheNotFoundUnchanged() {
		String problem = "{\"title\":\"Not Found\",\"status\":404,\"detail\":\"File " + ID + " not found\"}";
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(clientError(HttpStatus.NOT_FOUND, problem));

		assertThat(upload()).hasStatus(HttpStatus.NOT_FOUND)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyText()
			.isEqualTo(problem);
	}

	@Test
	void postOfOtherContentReturnsConflict() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(new FileHasOtherContentException(ID));

		assertThat(upload()).hasStatus(HttpStatus.CONFLICT)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":409,\"detail\":\"File " + ID
					+ " already has content. Create a new file for a new version.\"}");
	}

	@Test
	void postRejectedByTheRegulatoryApiReturnsItsConflictUnchanged() {
		String problem = "{\"title\":\"Conflict\",\"status\":409,\"detail\":\"File " + ID
				+ " already has content. Create a new file for a new version.\"}";
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(clientError(HttpStatus.CONFLICT, problem));

		assertThat(upload()).hasStatus(HttpStatus.CONFLICT).bodyText().isEqualTo(problem);
	}

	@Test
	void postOfATooLargeFileReturnsContentTooLarge() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(new FileTooLargeException(DataSize.ofMegabytes(50)));

		assertThat(upload()).hasStatus(HttpStatus.CONTENT_TOO_LARGE)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":413,\"detail\":\"The file is larger than 50 MB.\"}");
	}

	@Test
	void postOverTheMultipartLimitReturnsContentTooLargeWithTheConfiguredLimit() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(new MaxUploadSizeExceededException(DataSize.ofMegabytes(50).toBytes()));

		assertThat(upload()).hasStatus(HttpStatus.CONTENT_TOO_LARGE)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":413,\"detail\":\"The file is larger than 50 MB.\"}");
	}

	@Test
	void postOfANonPdfReturnsUnsupportedMediaType() {
		given(regulatoryFileContentService.storeContent(eq(ID), any())).willThrow(new NotAPdfException());

		assertThat(upload()).hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":415,\"detail\":\"Only PDF files are accepted.\"}");
	}

	@Test
	void postWhenS3FailsReturnsBadGatewayNamingS3() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(new S3RegulatoryFilesStorageException(SdkClientException.create("Unable to execute HTTP request")));

		assertThat(upload()).hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":502,\"detail\":\"S3 failed: Unable to execute HTTP request\"}");
	}

	@Test
	void postWhenTheAnnounceFailsReturnsBadGatewayAskingForARetry() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(new FileNotAnnouncedException(ID, SdkClientException.create("Unable to execute HTTP request")));

		assertThat(upload()).hasStatus(HttpStatus.BAD_GATEWAY)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":502,\"detail\":\"File " + ID
					+ " was stored but not announced. Upload the same file again to retry.\"}");
	}

	@Test
	void postWhenTheRegulatoryApiFailsReturnsBadGatewayNamingIt() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(HttpServerErrorException.create(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
					HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

		assertThat(upload()).hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":502,\"detail\":\"The Regulatory API returned 500\"}");
	}

	@Test
	void postWhenTheRegulatoryApiIsUnreachableReturnsBadGateway() {
		given(regulatoryFileContentService.storeContent(eq(ID), any()))
			.willThrow(new ResourceAccessException("Connection refused"));

		assertThat(upload()).hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":502,\"detail\":\"The Regulatory API is unavailable\"}");
	}

	@Test
	void getStreamsTheContentWithItsHeaders() {
		given(regulatoryFileContentService.findContent(ID)).willReturn(new RegulatoryFileContentResponseDto(
				new ByteArrayInputStream(PDF), "application/pdf", PDF.length, SHA256, "crr.pdf"));

		assertThat(mvc.get().uri("/api/v1/files/{id}/content", ID)).hasStatusOk()
			.hasContentType(MediaType.APPLICATION_PDF)
			.hasHeader(HttpHeaders.CONTENT_LENGTH, String.valueOf(PDF.length))
			.hasHeader(HttpHeaders.ETAG, "\"" + SHA256 + "\"")
			.hasHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"crr.pdf\"; filename*=UTF-8''crr.pdf")
			.body()
			.isEqualTo(PDF);
	}

	@Test
	void getOfANonAsciiFileNameEncodesIt() {
		given(regulatoryFileContentService.findContent(ID)).willReturn(new RegulatoryFileContentResponseDto(
				new ByteArrayInputStream(PDF), "application/pdf", PDF.length, SHA256, "Verordnung über DORA.pdf"));

		assertThat(mvc.get().uri("/api/v1/files/{id}/content", ID)).hasStatusOk()
			.headers()
			.hasValue(HttpHeaders.CONTENT_DISPOSITION,
					"attachment; filename=\"Verordnung ueber DORA.pdf\"; "
							+ "filename*=UTF-8''Verordnung%20%C3%BCber%20DORA.pdf");
	}

	@Test
	void getOfAFileWithoutContentReturnsNotFound() {
		given(regulatoryFileContentService.findContent(ID)).willThrow(new FileHasNoContentException(ID));

		assertThat(mvc.get().uri("/api/v1/files/{id}/content", ID)).hasStatus(HttpStatus.NOT_FOUND)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":404,\"detail\":\"File " + ID + " has no content.\"}");
	}

	@Test
	void getWhenS3FailsReturnsBadGateway() {
		given(regulatoryFileContentService.findContent(ID)).willThrow(new S3RegulatoryFilesStorageException(SdkClientException.create("S3 down")));

		assertThat(mvc.get().uri("/api/v1/files/{id}/content", ID)).hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.isLenientlyEqualTo("{\"status\":502,\"detail\":\"S3 failed: S3 down\"}");
	}

}
