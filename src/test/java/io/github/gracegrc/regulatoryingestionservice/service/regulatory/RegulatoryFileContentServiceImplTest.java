package io.github.gracegrc.regulatoryingestionservice.service.regulatory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;

import io.github.gracegrc.regulatoryingestionservice.boot.client.RegulatoryApiClient;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.IngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.EmptyFileException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasNoContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileTooLargeException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.NotAPdfException;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.storage.S3RegulatoryFilesStorageService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkClientException;

@ExtendWith(MockitoExtension.class)
class RegulatoryFileContentServiceImplTest {

	private static final UUID ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final UUID FRAMEWORK_ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final byte[] PDF = "%PDF-1.4\nregulation\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

	private static final String SHA256 = sha256(PDF);

	private static final String OBJECT_KEY = "files/" + ID + "/" + SHA256 + ".pdf";

	private static final String OTHER_SHA256 = "f".repeat(64);

	private static final RegulatoryApiFileResponseDto AWAITING_FILE = file(null, null);

	private static final RegulatoryApiFileResponseDto STORED_FILE = file(OBJECT_KEY, SHA256);

	private static final RegulatoryApiFileContentRequestDto CONTENT_REQUEST = new RegulatoryApiFileContentRequestDto(
			OBJECT_KEY, "application/pdf", (long) PDF.length, SHA256, "crr.pdf", "UPLOAD", "admin-console");

	@Mock
	private RegulatoryApiClient regulatoryApiClient;

	@Mock
	private S3RegulatoryFilesStorageService s3RegulatoryFilesStorageService;

	private RegulatoryFileContentServiceImpl regulatoryFileContentService;

	@BeforeEach
	void createService() {
		regulatoryFileContentService = new RegulatoryFileContentServiceImpl(regulatoryApiClient,
				s3RegulatoryFilesStorageService, DataSize.ofMegabytes(50));
	}

	private static RegulatoryApiFileResponseDto file(String objectKey, String sha256) {
		boolean stored = sha256 != null;
		return new RegulatoryApiFileResponseDto(ID, FRAMEWORK_ID, "CRR consolidated text", null, null, null,
				stored ? IngestionStatus.STORED : IngestionStatus.AWAITING_CONTENT, objectKey,
				stored ? "application/pdf" : null, stored ? (long) PDF.length : null, sha256, stored ? "crr.pdf" : null,
				stored ? "UPLOAD" : null, stored ? CREATED_AT : null, stored ? "admin-console" : null, null, CREATED_AT,
				"admin-console");
	}

	private static String sha256(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static RegulatoryFileContentRequestDto upload(String contentType, byte[] content) {
		return new RegulatoryFileContentRequestDto(new MockMultipartFile("file", "crr.pdf", contentType, content),
				"admin-console");
	}

	private static HttpClientErrorException conflict() {
		return HttpClientErrorException.create(HttpStatus.CONFLICT, "Conflict", null, new byte[0],
				StandardCharsets.UTF_8);
	}

	@Test
	void storeContentOfAFileWithoutContentUploadsTheObjectAndRecordsTheMetadata() throws IOException {
		RegulatoryFileContentRequestDto request = upload("application/pdf", PDF);
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiClient.storeFileContent(ID, CONTENT_REQUEST)).willReturn(STORED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, request)).isTrue();

		then(s3RegulatoryFilesStorageService).should()
			.put(OBJECT_KEY, "application/pdf", PDF.length, SHA256, request.file());
		then(regulatoryApiClient).should().storeFileContent(ID, CONTENT_REQUEST);
		then(s3RegulatoryFilesStorageService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentAcceptsAPdfContentTypeInUpperCaseWithParameters() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("Application/PDF; name=crr.pdf", PDF)))
			.isTrue();
	}

	@Test
	void storeContentWithoutAFileNameUsesTheFileId() {
		MultipartFile file = new MockMultipartFile("file", null, "application/pdf", PDF);
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);

		regulatoryFileContentService.storeContent(ID, new RegulatoryFileContentRequestDto(file, "admin-console"));

		then(regulatoryApiClient).should()
			.storeFileContent(ID, new RegulatoryApiFileContentRequestDto(OBJECT_KEY, "application/pdf",
					(long) PDF.length, SHA256, ID + ".pdf", "UPLOAD", "admin-console"));
	}

	@Test
	void storeContentWithTheStoredChecksumChangesNothing() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(STORED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isFalse();

		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
		then(regulatoryApiClient).should().findFileById(ID);
		then(regulatoryApiClient).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentWithAnotherChecksumThrowsOtherContentWithoutUploading() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(file("files/" + ID + "/" + OTHER_SHA256 + ".pdf",
				OTHER_SHA256));

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(FileHasOtherContentException.class)
			.hasMessage("File " + ID + " already has content. Create a new file for a new version.");
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void storeContentRejectedByTheRegulatoryApiDeletesTheObjectAndKeepsTheConflict() {
		HttpClientErrorException conflict = conflict();
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiClient.storeFileContent(ID, CONTENT_REQUEST)).willThrow(conflict);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isSameAs(conflict);
		then(s3RegulatoryFilesStorageService).should().delete(OBJECT_KEY);
	}

	@Test
	void storeContentRejectedByTheRegulatoryApiKeepsTheConflictWhenTheObjectCannotBeDeleted() {
		HttpClientErrorException conflict = conflict();
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiClient.storeFileContent(ID, CONTENT_REQUEST)).willThrow(conflict);
		willThrow(SdkClientException.create("S3 down")).given(s3RegulatoryFilesStorageService).delete(OBJECT_KEY);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isSameAs(conflict);
	}

	@Test
	void storeContentWhenTheRegulatoryApiFailsKeepsTheObject() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiClient.storeFileContent(ID, CONTENT_REQUEST)).willThrow(HttpServerErrorException
			.create(HttpStatus.SERVICE_UNAVAILABLE, "Service Unavailable", null, new byte[0], StandardCharsets.UTF_8));

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(HttpServerErrorException.class);
		then(s3RegulatoryFilesStorageService).should()
			.put(anyString(), anyString(), anyLong(), anyString(), any());
		then(s3RegulatoryFilesStorageService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentWhenS3FailsRecordsNothing() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);
		willThrow(SdkClientException.create("S3 down")).given(s3RegulatoryFilesStorageService)
			.put(anyString(), anyString(), anyLong(), anyString(), any());

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(SdkClientException.class);
		then(regulatoryApiClient).should().findFileById(ID);
		then(regulatoryApiClient).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentOfAnEmptyFileThrowsEmpty() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", new byte[0])))
			.isInstanceOf(EmptyFileException.class);
		then(regulatoryApiClient).shouldHaveNoInteractions();
	}

	@Test
	void storeContentOverTheLimitThrowsTooLarge() {
		regulatoryFileContentService = new RegulatoryFileContentServiceImpl(regulatoryApiClient,
				s3RegulatoryFilesStorageService, DataSize.ofBytes(PDF.length - 1));

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(FileTooLargeException.class)
			.hasMessage("The file is larger than 0 MB.");
		then(regulatoryApiClient).shouldHaveNoInteractions();
	}

	@Test
	void storeContentAtTheLimitIsAccepted() {
		regulatoryFileContentService = new RegulatoryFileContentServiceImpl(regulatoryApiClient,
				s3RegulatoryFilesStorageService, DataSize.ofBytes(PDF.length));
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isTrue();
	}

	@Test
	void storeContentWithAnotherContentTypeThrowsNotAPdf() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("text/plain", PDF)))
			.isInstanceOf(NotAPdfException.class)
			.hasMessage("Only PDF files are accepted.");
		then(regulatoryApiClient).shouldHaveNoInteractions();
	}

	@Test
	void storeContentWithoutAContentTypeThrowsNotAPdf() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload(null, PDF)))
			.isInstanceOf(NotAPdfException.class);
	}

	@Test
	void storeContentWithAnInvalidContentTypeThrowsNotAPdf() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("not a type", PDF)))
			.isInstanceOf(NotAPdfException.class);
	}

	@Test
	void storeContentWithoutThePdfHeaderThrowsNotAPdf() {
		byte[] renamed = "PK\u0003\u0004 a zip renamed to .pdf".getBytes(StandardCharsets.ISO_8859_1);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", renamed)))
			.isInstanceOf(NotAPdfException.class);
		then(regulatoryApiClient).shouldHaveNoInteractions();
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void storeContentShorterThanThePdfHeaderThrowsNotAPdf() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID,
				upload("application/pdf", "%PD".getBytes(StandardCharsets.US_ASCII))))
			.isInstanceOf(NotAPdfException.class);
	}

	@Test
	void storeContentWhenThePartCannotBeReadThrowsUnchecked() {
		MultipartFile unreadable = new MockMultipartFile("file", "crr.pdf", "application/pdf", PDF) {
			@Override
			public InputStream getInputStream() throws IOException {
				throw new IOException("disk failed");
			}
		};

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID,
				new RegulatoryFileContentRequestDto(unreadable, "admin-console")))
			.isInstanceOf(UncheckedIOException.class);
	}

	@Test
	void findContentReturnsTheObjectWithTheStoredMetadata() {
		InputStream object = new ByteArrayInputStream(PDF);
		given(regulatoryApiClient.findFileById(ID)).willReturn(STORED_FILE);
		given(s3RegulatoryFilesStorageService.get(OBJECT_KEY)).willReturn(object);

		assertThat(regulatoryFileContentService.findContent(ID)).isEqualTo(
				new RegulatoryFileContentResponseDto(object, "application/pdf", PDF.length, SHA256, "crr.pdf"));
	}

	@Test
	void findContentOfAFileWithoutContentThrowsNoContent() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);

		assertThatThrownBy(() -> regulatoryFileContentService.findContent(ID))
			.isInstanceOf(FileHasNoContentException.class)
			.hasMessage("File " + ID + " has no content.");
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void deleteFileDeletesTheRowThenTheObject() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(STORED_FILE);

		regulatoryFileContentService.deleteFile(ID);

		InOrder inOrder = inOrder(regulatoryApiClient, s3RegulatoryFilesStorageService);
		then(regulatoryApiClient).should(inOrder).deleteFile(ID);
		then(s3RegulatoryFilesStorageService).should(inOrder).delete(OBJECT_KEY);
	}

	@Test
	void deleteFileWithoutContentDeletesOnlyTheRow() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(AWAITING_FILE);

		regulatoryFileContentService.deleteFile(ID);

		then(regulatoryApiClient).should().deleteFile(ID);
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void deleteFileRefusedByTheRegulatoryApiKeepsTheObject() {
		HttpClientErrorException conflict = conflict();
		given(regulatoryApiClient.findFileById(ID)).willReturn(STORED_FILE);
		willThrow(conflict).given(regulatoryApiClient).deleteFile(ID);

		assertThatThrownBy(() -> regulatoryFileContentService.deleteFile(ID)).isSameAs(conflict);
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void deleteFileSucceedsWhenTheObjectCannotBeDeleted() {
		given(regulatoryApiClient.findFileById(ID)).willReturn(STORED_FILE);
		willThrow(SdkClientException.create("S3 down")).given(s3RegulatoryFilesStorageService).delete(OBJECT_KEY);

		regulatoryFileContentService.deleteFile(ID);

		then(regulatoryApiClient).should().deleteFile(ID);
	}

}
