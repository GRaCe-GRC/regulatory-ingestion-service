package io.github.gracegrc.regulatoryingestionservice.service.model.exception;

public class S3RegulatoryFilesStorageException extends RuntimeException {

	public S3RegulatoryFilesStorageException(Throwable cause) {
		super(cause.getMessage(), cause);
	}

}
