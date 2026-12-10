package io.github.gracegrc.regulatoryingestionservice.domain.model.dto;

import java.time.Instant;
import java.util.UUID;

public record RegulatoryRequirementResponseDto(
		UUID id,
		UUID fileId,
		UUID parentRequirementId,
		String provisionRef,
		String heading,
		String text,
		ReviewStatus status,
		String reviewedBy,
		Instant reviewedAt,
		String reviewComment,
		Instant createdAt,
		String createdBy) {
}
