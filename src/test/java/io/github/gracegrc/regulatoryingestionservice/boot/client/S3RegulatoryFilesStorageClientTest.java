package io.github.gracegrc.regulatoryingestionservice.boot.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

@ExtendWith(MockitoExtension.class)
class S3RegulatoryFilesStorageClientTest {

	private static final String BUCKET = "regulatory-files";

	private static final String KEY = "files/c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50/"
			+ "b2afb475952990a9b62d9fc2969c9c67255463c5303ab993c8a9ad1ae6194622.pdf";

	private static final String SHA256 = "b2afb475952990a9b62d9fc2969c9c67255463c5303ab993c8a9ad1ae6194622";

	private static final byte[] CONTENT = "%PDF-1.4 content".getBytes(StandardCharsets.US_ASCII);

	@Mock
	private S3Client s3Client;

	@Captor
	private ArgumentCaptor<PutObjectRequest> putRequest;

	@Captor
	private ArgumentCaptor<RequestBody> putBody;

	private S3RegulatoryFilesStorageClient s3RegulatoryFilesStorageClient;

	@BeforeEach
	void createClient() {
		s3RegulatoryFilesStorageClient = new S3RegulatoryFilesStorageClient(s3Client, BUCKET);
	}

	@Test
	void putWritesTheObjectWithItsContentTypeLengthAndChecksum() throws IOException {
		given(s3Client.putObject(putRequest.capture(), putBody.capture()))
			.willReturn(PutObjectResponse.builder().build());

		s3RegulatoryFilesStorageClient.put(KEY, "application/pdf", CONTENT.length, SHA256,
				new ByteArrayResource(CONTENT));

		assertThat(putRequest.getValue()).isEqualTo(PutObjectRequest.builder()
			.bucket(BUCKET)
			.key(KEY)
			.contentType("application/pdf")
			.contentLength((long) CONTENT.length)
			.checksumSHA256("sq+0dZUpkKm2LZ/ClpycZyVUY8UwOrmTyKmtGuYZRiI=")
			.build());
		assertThat(putBody.getValue().optionalContentLength()).contains((long) CONTENT.length);
		assertThat(putBody.getValue().contentType()).isEqualTo("application/pdf");
		try (InputStream body = putBody.getValue().contentStreamProvider().newStream()) {
			assertThat(body.readAllBytes()).isEqualTo(CONTENT);
		}
	}

	@Test
	void putWhenTheContentCannotBeReadThrowsUnchecked() {
		InputStreamSource unreadable = () -> {
			throw new IOException("disk failed");
		};
		given(s3Client.putObject(any(PutObjectRequest.class), putBody.capture()))
			.willReturn(PutObjectResponse.builder().build());

		s3RegulatoryFilesStorageClient.put(KEY, "application/pdf", CONTENT.length, SHA256, unreadable);

		assertThatThrownBy(() -> putBody.getValue().contentStreamProvider().newStream())
			.isInstanceOf(UncheckedIOException.class)
			.hasMessageContaining("disk failed");
	}

	@Test
	void getReturnsTheObjectContent() throws IOException {
		ResponseInputStream<GetObjectResponse> object = new ResponseInputStream<>(GetObjectResponse.builder().build(),
				AbortableInputStream.create(new ByteArrayInputStream(CONTENT)));
		given(s3Client.getObject(GetObjectRequest.builder().bucket(BUCKET).key(KEY).build())).willReturn(object);

		try (InputStream content = s3RegulatoryFilesStorageClient.get(KEY)) {
			assertThat(content.readAllBytes()).isEqualTo(CONTENT);
		}
	}

	@Test
	void deleteDeletesTheObject() {
		s3RegulatoryFilesStorageClient.delete(KEY);

		then(s3Client).should().deleteObject(DeleteObjectRequest.builder().bucket(BUCKET).key(KEY).build());
	}

}
