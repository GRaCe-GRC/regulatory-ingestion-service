package io.github.gracegrc.regulatoryingestionservice.service.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import io.github.gracegrc.regulatoryingestionservice.boot.client.S3RegulatoryFilesStorageClient;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.S3RegulatoryFilesStorageException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import software.amazon.awssdk.core.exception.SdkClientException;

@ExtendWith(MockitoExtension.class)
class S3RegulatoryFilesStorageServiceImplTest {

	private static final String KEY = "files/c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50/" + "a".repeat(64) + ".pdf";

	private static final byte[] CONTENT = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

	@Mock
	private S3RegulatoryFilesStorageClient s3RegulatoryFilesStorageClient;

	@InjectMocks
	private S3RegulatoryFilesStorageServiceImpl s3RegulatoryFilesStorageService;

	@Test
	void putDelegatesToTheClient() {
		ByteArrayResource content = new ByteArrayResource(CONTENT);

		s3RegulatoryFilesStorageService.put(KEY, "application/pdf", CONTENT.length, "a".repeat(64), content);

		then(s3RegulatoryFilesStorageClient).should()
			.put(KEY, "application/pdf", CONTENT.length, "a".repeat(64), content);
	}

	@Test
	void getReturnsTheClientStream() {
		InputStream object = new ByteArrayInputStream(CONTENT);
		given(s3RegulatoryFilesStorageClient.get(KEY)).willReturn(object);

		assertThat(s3RegulatoryFilesStorageService.get(KEY)).isSameAs(object);
	}

	@Test
	void deleteDelegatesToTheClient() {
		s3RegulatoryFilesStorageService.delete(KEY);

		then(s3RegulatoryFilesStorageClient).should().delete(KEY);
	}

	@Test
	void putWhenS3FailsThrowsItsOwnException() {
		ByteArrayResource content = new ByteArrayResource(CONTENT);
		SdkClientException failure = SdkClientException.create("S3 down");
		willThrow(failure).given(s3RegulatoryFilesStorageClient)
			.put(KEY, "application/pdf", CONTENT.length, "a".repeat(64), content);

		assertThatThrownBy(
				() -> s3RegulatoryFilesStorageService.put(KEY, "application/pdf", CONTENT.length, "a".repeat(64), content))
			.isInstanceOf(S3RegulatoryFilesStorageException.class)
			.hasMessage("S3 down")
			.hasCause(failure);
	}

	@Test
	void getWhenS3FailsThrowsItsOwnException() {
		given(s3RegulatoryFilesStorageClient.get(KEY)).willThrow(SdkClientException.create("S3 down"));

		assertThatThrownBy(() -> s3RegulatoryFilesStorageService.get(KEY))
			.isInstanceOf(S3RegulatoryFilesStorageException.class)
			.hasMessage("S3 down");
	}

	@Test
	void deleteWhenS3FailsThrowsItsOwnException() {
		willThrow(SdkClientException.create("S3 down")).given(s3RegulatoryFilesStorageClient).delete(KEY);

		assertThatThrownBy(() -> s3RegulatoryFilesStorageService.delete(KEY))
			.isInstanceOf(S3RegulatoryFilesStorageException.class)
			.hasMessage("S3 down");
	}

}
