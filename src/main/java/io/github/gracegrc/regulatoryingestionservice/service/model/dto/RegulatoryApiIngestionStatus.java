package io.github.gracegrc.regulatoryingestionservice.service.model.dto;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public enum RegulatoryApiIngestionStatus {

	AWAITING_CONTENT, STORED, INGESTED,

	@JsonEnumDefaultValue
	UNKNOWN

}
