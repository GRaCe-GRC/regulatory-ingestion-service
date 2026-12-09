package io.github.gracegrc.regulatoryingestionservice.service.storage;

import io.github.gracegrc.regulatoryingestionservice.boot.client.S3RegulatoryFilesStorageClient;
import java.io.InputStream;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Service;

@Service
public class S3RegulatoryFilesStorageServiceImpl implements S3RegulatoryFilesStorageService {

	private final S3RegulatoryFilesStorageClient s3RegulatoryFilesStorageClient;

	public S3RegulatoryFilesStorageServiceImpl(S3RegulatoryFilesStorageClient s3RegulatoryFilesStorageClient) {
		this.s3RegulatoryFilesStorageClient = s3RegulatoryFilesStorageClient;
	}

	@Override
	public void put(String key, String contentType, long sizeBytes, String sha256, InputStreamSource content) {
		s3RegulatoryFilesStorageClient.put(key, contentType, sizeBytes, sha256, content);
	}

	@Override
	public InputStream get(String key) {
		return s3RegulatoryFilesStorageClient.get(key);
	}

	@Override
	public void delete(String key) {
		s3RegulatoryFilesStorageClient.delete(key);
	}

}
