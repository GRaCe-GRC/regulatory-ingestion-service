package io.github.gracegrc.regulatoryingestionservice.service.model.exception;

public class SnsRegulationIngestedPublishException extends RuntimeException {

	public SnsRegulationIngestedPublishException(Throwable cause) {
		super(cause.getMessage(), cause);
	}

}
