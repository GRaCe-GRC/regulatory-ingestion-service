package io.github.gracegrc.regulatoryingestionservice.domain.model.exception;

public class EmptyFileException extends RuntimeException {

	public EmptyFileException() {
		super("must not be empty");
	}

}
