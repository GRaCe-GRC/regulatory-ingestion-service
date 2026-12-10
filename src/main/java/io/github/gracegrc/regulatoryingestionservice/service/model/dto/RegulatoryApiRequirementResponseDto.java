package io.github.gracegrc.regulatoryingestionservice.service.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.UUID;

public record RegulatoryApiRequirementResponseDto(
		UUID id,
		UUID fileId,
		UUID parentRequirementId,
		String provisionRef,
		String heading,
		String text,
		@JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE)
		RegulatoryApiReviewStatus status,
		String reviewedBy,
		Instant reviewedAt,
		String reviewComment,
		Instant createdAt,
		String createdBy) {
}
