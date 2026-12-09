package io.github.gracegrc.regulatoryingestionservice.boot.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Component
public class S3RegulatoryFilesStorageClient {

	private final S3Client s3Client;

	private final String bucket;

	public S3RegulatoryFilesStorageClient(S3Client s3Client, @Value("${regulatory-files.bucket}") String bucket) {
		this.s3Client = s3Client;
		this.bucket = bucket;
	}

	public void put(String key, String contentType, long sizeBytes, String sha256, InputStreamSource content) {
		PutObjectRequest request = PutObjectRequest.builder()
			.bucket(bucket)
			.key(key)
			.contentType(contentType)
			.contentLength(sizeBytes)
			.checksumSHA256(Base64.getEncoder().encodeToString(HexFormat.of().parseHex(sha256)))
			.build();
		s3Client.putObject(request, RequestBody.fromContentProvider(() -> open(content), sizeBytes, contentType));
	}

	public InputStream get(String key) {
		return s3Client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
	}

	public void delete(String key) {
		s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
	}

	private static InputStream open(InputStreamSource content) {
		try {
			return content.getInputStream();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

}
