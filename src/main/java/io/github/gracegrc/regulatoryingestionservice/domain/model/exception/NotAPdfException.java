package io.github.gracegrc.regulatoryingestionservice.domain.model.exception;

public class NotAPdfException extends RuntimeException {

	public NotAPdfException() {
		super("Only PDF files are accepted.");
	}

}
