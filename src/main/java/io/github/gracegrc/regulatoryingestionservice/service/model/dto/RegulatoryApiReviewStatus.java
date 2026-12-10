package io.github.gracegrc.regulatoryingestionservice.service.model.dto;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public enum RegulatoryApiReviewStatus {

	PENDING, APPROVED, REJECTED,

	@JsonEnumDefaultValue
	UNKNOWN

}
