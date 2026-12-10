package io.github.gracegrc.regulatoryingestionservice.domain.model.exception;

public class UnknownReviewStatusException extends RuntimeException {

	private final String field;

	public UnknownReviewStatusException(String field) {
		super("Unknown review status in " + field);
		this.field = field;
	}

	public String getField() {
		return field;
	}

}
