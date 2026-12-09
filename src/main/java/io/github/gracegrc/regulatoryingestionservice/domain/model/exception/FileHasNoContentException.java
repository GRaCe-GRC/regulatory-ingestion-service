package io.github.gracegrc.regulatoryingestionservice.domain.model.exception;

import java.util.UUID;

public class FileHasNoContentException extends RuntimeException {

	public FileHasNoContentException(UUID id) {
		super("File " + id + " has no content.");
	}

}
