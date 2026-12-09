package io.github.gracegrc.regulatoryingestionservice.domain.model.exception;

import org.springframework.util.unit.DataSize;

public class FileTooLargeException extends RuntimeException {

	public FileTooLargeException(DataSize maxFileSize) {
		super("The file is larger than " + maxFileSize.toMegabytes() + " MB.");
	}

}
