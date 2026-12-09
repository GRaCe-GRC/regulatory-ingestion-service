package io.github.gracegrc.regulatoryingestionservice.service.storage;

import io.github.gracegrc.regulatoryingestionservice.boot.client.S3RegulatoryFilesStorageClient;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.S3RegulatoryFilesStorageException;
import java.io.InputStream;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;

@Service
public class S3RegulatoryFilesStorageServiceImpl implements S3RegulatoryFilesStorageService {

	private final S3RegulatoryFilesStorageClient s3RegulatoryFilesStorageClient;

	public S3RegulatoryFilesStorageServiceImpl(S3RegulatoryFilesStorageClient s3RegulatoryFilesStorageClient) {
		this.s3RegulatoryFilesStorageClient = s3RegulatoryFilesStorageClient;
	}

	@Override
	public void put(String key, String contentType, long sizeBytes, String sha256, InputStreamSource content) {
		try {
			s3RegulatoryFilesStorageClient.put(key, contentType, sizeBytes, sha256, content);
		}
		catch (SdkException ex) {
			throw new S3RegulatoryFilesStorageException(ex);
		}
	}

	@Override
	public InputStream get(String key) {
		try {
			return s3RegulatoryFilesStorageClient.get(key);
		}
		catch (SdkException ex) {
			throw new S3RegulatoryFilesStorageException(ex);
		}
	}

	@Override
	public void delete(String key) {
		try {
			s3RegulatoryFilesStorageClient.delete(key);
		}
		catch (SdkException ex) {
			throw new S3RegulatoryFilesStorageException(ex);
		}
	}

}
