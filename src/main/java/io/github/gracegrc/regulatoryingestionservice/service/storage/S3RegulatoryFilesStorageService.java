package io.github.gracegrc.regulatoryingestionservice.service.storage;

import java.io.InputStream;
import org.springframework.core.io.InputStreamSource;

public interface S3RegulatoryFilesStorageService {

	void put(String key, String contentType, long sizeBytes, String sha256, InputStreamSource content);

	InputStream get(String key);

	void delete(String key);

}
