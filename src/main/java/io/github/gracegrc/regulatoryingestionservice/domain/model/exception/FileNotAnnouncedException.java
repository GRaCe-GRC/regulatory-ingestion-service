package io.github.gracegrc.regulatoryingestionservice.domain.model.exception;

import java.util.UUID;

public class FileNotAnnouncedException extends RuntimeException {

	public FileNotAnnouncedException(UUID id, Throwable cause) {
		super("File " + id + " was stored but not announced. Upload the same file again to retry.", cause);
	}

}
