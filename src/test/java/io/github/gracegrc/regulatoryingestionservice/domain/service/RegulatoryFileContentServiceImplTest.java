package io.github.gracegrc.regulatoryingestionservice.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.EmptyFileException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasNoContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileNotAnnouncedException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileTooLargeException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.NotAPdfException;
import io.github.gracegrc.regulatoryingestionservice.service.messaging.SnsRegulationIngestedPublisherService;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.S3RegulatoryFilesStorageException;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.SnsRegulationIngestedPublishException;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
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
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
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

	private static final String BUCKET = "grace-grc-regulatory-files";

	private static final RegulatoryApiFileResponseDto AWAITING_FILE = file(null, null);

	private static final RegulatoryApiFileResponseDto STORED_FILE = file(OBJECT_KEY, SHA256);

	private static final RegulatoryApiFileResponseDto INGESTED_FILE = withStatus(STORED_FILE,
			RegulatoryApiIngestionStatus.INGESTED);

	private static final RegulatoryApiFileContentRequestDto CONTENT_REQUEST = new RegulatoryApiFileContentRequestDto(
			OBJECT_KEY, "application/pdf", (long) PDF.length, SHA256, "crr.pdf", "UPLOAD", "admin-console");

	@Mock
	private RegulatoryApiService regulatoryApiService;

	@Mock
	private S3RegulatoryFilesStorageService s3RegulatoryFilesStorageService;

	@Mock
	private SnsRegulationIngestedPublisherService snsRegulationIngestedPublisherService;

	@Captor
	private ArgumentCaptor<RegulationIngestedEvent> event;

	private RegulatoryFileContentServiceImpl regulatoryFileContentService;

	@BeforeEach
	void createService() {
		regulatoryFileContentService = service(DataSize.ofMegabytes(50));
	}

	private RegulatoryFileContentServiceImpl service(DataSize maxFileSize) {
		return new RegulatoryFileContentServiceImpl(regulatoryApiService, s3RegulatoryFilesStorageService,
				snsRegulationIngestedPublisherService, maxFileSize, BUCKET);
	}

	private static RegulatoryApiFileResponseDto withStatus(RegulatoryApiFileResponseDto file, RegulatoryApiIngestionStatus status) {
		return new RegulatoryApiFileResponseDto(file.id(), file.frameworkId(), file.title(), file.sourceUrl(),
				file.versionLabel(), file.publicationDate(), status, file.objectKey(), file.contentType(),
				file.sizeBytes(), file.sha256(), file.originalFileName(), file.acquisitionMethod(), file.storedAt(),
				file.storedBy(), file.ingestedAt(), file.createdAt(), file.createdBy());
	}

	private static void assertRegulationIngested(RegulationIngestedEvent event) {
		assertThat(event.eventId()).isNotNull();
		assertThat(event.occurredAt()).isNotNull();
		assertThat(event).usingRecursiveComparison()
			.ignoringFields("eventId", "occurredAt")
			.isEqualTo(new RegulationIngestedEvent(null, "RegulationIngested", 1, null, ID, FRAMEWORK_ID, BUCKET,
					OBJECT_KEY, "application/pdf", PDF.length, SHA256, "crr.pdf", "UPLOAD"));
	}

	private static RegulatoryApiFileResponseDto file(String objectKey, String sha256) {
		boolean stored = sha256 != null;
		return new RegulatoryApiFileResponseDto(ID, FRAMEWORK_ID, "CRR consolidated text", null, null, null,
				stored ? RegulatoryApiIngestionStatus.STORED : RegulatoryApiIngestionStatus.AWAITING_CONTENT, objectKey,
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
	void storeContentOfAFileWithoutContentStoresRecordsAnnouncesAndMarksItIngested() throws IOException {
		RegulatoryFileContentRequestDto request = upload("application/pdf", PDF);
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willReturn(STORED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, request)).isTrue();

		InOrder inOrder = inOrder(s3RegulatoryFilesStorageService, regulatoryApiService,
				snsRegulationIngestedPublisherService);
		then(s3RegulatoryFilesStorageService).should(inOrder)
			.put(OBJECT_KEY, "application/pdf", PDF.length, SHA256, request.file());
		then(regulatoryApiService).should(inOrder).storeFileContent(ID, CONTENT_REQUEST);
		then(snsRegulationIngestedPublisherService).should(inOrder).publish(event.capture());
		then(regulatoryApiService).should(inOrder).updateFileIngestionStatus(ID, RegulatoryApiIngestionStatus.INGESTED);
		then(s3RegulatoryFilesStorageService).shouldHaveNoMoreInteractions();
		assertRegulationIngested(event.getValue());
	}

	@Test
	void storeContentRecordedByAConcurrentUploadThatIsAlreadyIngestedDoesNotAnnounceAgain() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willReturn(INGESTED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isTrue();

		then(snsRegulationIngestedPublisherService).shouldHaveNoInteractions();
		then(regulatoryApiService).should().findRegulatoryApiFile(ID);
		then(regulatoryApiService).should().storeFileContent(ID, CONTENT_REQUEST);
		then(regulatoryApiService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentWhenThePublishFailsKeepsTheObjectAndTheStoredStatus() {
		SnsRegulationIngestedPublishException failure = new SnsRegulationIngestedPublishException(
				SdkClientException.create("SNS down"));
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willReturn(STORED_FILE);
		given(snsRegulationIngestedPublisherService.publish(any())).willThrow(failure);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(FileNotAnnouncedException.class)
			.hasMessage("File " + ID + " was stored but not announced. Upload the same file again to retry.")
			.hasCause(failure);
		then(s3RegulatoryFilesStorageService).should()
			.put(anyString(), anyString(), anyLong(), anyString(), any());
		then(s3RegulatoryFilesStorageService).shouldHaveNoMoreInteractions();
		then(regulatoryApiService).should().findRegulatoryApiFile(ID);
		then(regulatoryApiService).should().storeFileContent(ID, CONTENT_REQUEST);
		then(regulatoryApiService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentWhenMarkingItIngestedFailsKeepsTheObjectAndTheFailure() {
		HttpServerErrorException failure = HttpServerErrorException.create(HttpStatus.SERVICE_UNAVAILABLE,
				"Service Unavailable", null, new byte[0], StandardCharsets.UTF_8);
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willReturn(STORED_FILE);
		willThrow(failure).given(regulatoryApiService).updateFileIngestionStatus(ID, RegulatoryApiIngestionStatus.INGESTED);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isSameAs(failure);
		then(snsRegulationIngestedPublisherService).should().publish(any());
		then(s3RegulatoryFilesStorageService).should()
			.put(anyString(), anyString(), anyLong(), anyString(), any());
		then(s3RegulatoryFilesStorageService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentAcceptsAPdfContentTypeInUpperCaseWithParameters() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willReturn(STORED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("Application/PDF; name=crr.pdf", PDF)))
			.isTrue();
	}

	@Test
	void storeContentWithoutAFileNameUsesTheFileId() {
		MultipartFile file = new MockMultipartFile("file", null, "application/pdf", PDF);
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(eq(ID), any())).willReturn(STORED_FILE);

		regulatoryFileContentService.storeContent(ID, new RegulatoryFileContentRequestDto(file, "admin-console"));

		then(regulatoryApiService).should()
			.storeFileContent(ID, new RegulatoryApiFileContentRequestDto(OBJECT_KEY, "application/pdf",
					(long) PDF.length, SHA256, ID + ".pdf", "UPLOAD", "admin-console"));
	}

	@Test
	void storeContentWithTheChecksumOfAnIngestedFileChangesNothing() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(INGESTED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isFalse();

		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
		then(snsRegulationIngestedPublisherService).shouldHaveNoInteractions();
		then(regulatoryApiService).should().findRegulatoryApiFile(ID);
		then(regulatoryApiService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentWithTheChecksumOfAStoredFileAnnouncesItAgainAndMarksItIngested() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(STORED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isFalse();

		InOrder inOrder = inOrder(snsRegulationIngestedPublisherService, regulatoryApiService);
		then(snsRegulationIngestedPublisherService).should(inOrder).publish(event.capture());
		then(regulatoryApiService).should(inOrder).updateFileIngestionStatus(ID, RegulatoryApiIngestionStatus.INGESTED);
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
		assertRegulationIngested(event.getValue());
	}

	@Test
	void everyAnnounceOfTheSameFileHasANewEventId() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(STORED_FILE);

		regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF));
		regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF));

		then(snsRegulationIngestedPublisherService).should(times(2)).publish(event.capture());
		List<RegulationIngestedEvent> events = event.getAllValues();
		assertThat(events.get(0).eventId()).isNotEqualTo(events.get(1).eventId());
	}

	@Test
	void storeContentWithTheChecksumOfAFileInALaterStatusChangesNothing() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(withStatus(STORED_FILE, RegulatoryApiIngestionStatus.UNKNOWN));

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isFalse();

		then(snsRegulationIngestedPublisherService).shouldHaveNoInteractions();
	}

	@Test
	void storeContentWithAnotherChecksumThrowsOtherContentWithoutUploading() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(file("files/" + ID + "/" + OTHER_SHA256 + ".pdf",
				OTHER_SHA256));

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(FileHasOtherContentException.class)
			.hasMessage("File " + ID + " already has content. Create a new file for a new version.");
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void storeContentRejectedByTheRegulatoryApiDeletesTheObjectAndKeepsTheConflict() {
		HttpClientErrorException conflict = conflict();
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willThrow(conflict);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isSameAs(conflict);
		then(s3RegulatoryFilesStorageService).should().delete(OBJECT_KEY);
	}

	@Test
	void storeContentRejectedByTheRegulatoryApiKeepsTheConflictWhenTheObjectCannotBeDeleted() {
		HttpClientErrorException conflict = conflict();
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willThrow(conflict);
		willThrow(new S3RegulatoryFilesStorageException(SdkClientException.create("S3 down"))).given(s3RegulatoryFilesStorageService).delete(OBJECT_KEY);

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isSameAs(conflict);
	}

	@Test
	void storeContentWhenTheRegulatoryApiFailsKeepsTheObject() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willThrow(HttpServerErrorException
			.create(HttpStatus.SERVICE_UNAVAILABLE, "Service Unavailable", null, new byte[0], StandardCharsets.UTF_8));

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(HttpServerErrorException.class);
		then(s3RegulatoryFilesStorageService).should()
			.put(anyString(), anyString(), anyLong(), anyString(), any());
		then(s3RegulatoryFilesStorageService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentWhenS3FailsRecordsNothing() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		willThrow(new S3RegulatoryFilesStorageException(SdkClientException.create("S3 down"))).given(s3RegulatoryFilesStorageService)
			.put(anyString(), anyString(), anyLong(), anyString(), any());

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(S3RegulatoryFilesStorageException.class);
		then(regulatoryApiService).should().findRegulatoryApiFile(ID);
		then(regulatoryApiService).shouldHaveNoMoreInteractions();
	}

	@Test
	void storeContentOfAnEmptyFileThrowsEmpty() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", new byte[0])))
			.isInstanceOf(EmptyFileException.class);
		then(regulatoryApiService).shouldHaveNoInteractions();
	}

	@Test
	void storeContentOverTheLimitThrowsTooLarge() {
		regulatoryFileContentService = service(DataSize.ofBytes(PDF.length - 1));

		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF)))
			.isInstanceOf(FileTooLargeException.class)
			.hasMessage("The file is larger than 0 MB.");
		then(regulatoryApiService).shouldHaveNoInteractions();
	}

	@Test
	void storeContentAtTheLimitIsAccepted() {
		regulatoryFileContentService = service(DataSize.ofBytes(PDF.length));
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);
		given(regulatoryApiService.storeFileContent(ID, CONTENT_REQUEST)).willReturn(STORED_FILE);

		assertThat(regulatoryFileContentService.storeContent(ID, upload("application/pdf", PDF))).isTrue();
	}

	@Test
	void storeContentWithAnotherContentTypeThrowsNotAPdf() {
		assertThatThrownBy(() -> regulatoryFileContentService.storeContent(ID, upload("text/plain", PDF)))
			.isInstanceOf(NotAPdfException.class)
			.hasMessage("Only PDF files are accepted.");
		then(regulatoryApiService).shouldHaveNoInteractions();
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
		then(regulatoryApiService).shouldHaveNoInteractions();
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
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(STORED_FILE);
		given(s3RegulatoryFilesStorageService.get(OBJECT_KEY)).willReturn(object);

		assertThat(regulatoryFileContentService.findContent(ID)).isEqualTo(
				new RegulatoryFileContentResponseDto(object, "application/pdf", PDF.length, SHA256, "crr.pdf"));
	}

	@Test
	void findContentOfAFileWithoutContentThrowsNoContent() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);

		assertThatThrownBy(() -> regulatoryFileContentService.findContent(ID))
			.isInstanceOf(FileHasNoContentException.class)
			.hasMessage("File " + ID + " has no content.");
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void deleteFileDeletesTheRowThenTheObject() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(STORED_FILE);

		regulatoryFileContentService.deleteFile(ID);

		InOrder inOrder = inOrder(regulatoryApiService, s3RegulatoryFilesStorageService);
		then(regulatoryApiService).should(inOrder).deleteFile(ID);
		then(s3RegulatoryFilesStorageService).should(inOrder).delete(OBJECT_KEY);
	}

	@Test
	void deleteFileWithoutContentDeletesOnlyTheRow() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(AWAITING_FILE);

		regulatoryFileContentService.deleteFile(ID);

		then(regulatoryApiService).should().deleteFile(ID);
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void deleteFileRefusedByTheRegulatoryApiKeepsTheObject() {
		HttpClientErrorException conflict = conflict();
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(STORED_FILE);
		willThrow(conflict).given(regulatoryApiService).deleteFile(ID);

		assertThatThrownBy(() -> regulatoryFileContentService.deleteFile(ID)).isSameAs(conflict);
		then(s3RegulatoryFilesStorageService).shouldHaveNoInteractions();
	}

	@Test
	void deleteFileSucceedsWhenTheObjectCannotBeDeleted() {
		given(regulatoryApiService.findRegulatoryApiFile(ID)).willReturn(STORED_FILE);
		willThrow(new S3RegulatoryFilesStorageException(SdkClientException.create("S3 down"))).given(s3RegulatoryFilesStorageService).delete(OBJECT_KEY);

		regulatoryFileContentService.deleteFile(ID);

		then(regulatoryApiService).should().deleteFile(ID);
	}

}
