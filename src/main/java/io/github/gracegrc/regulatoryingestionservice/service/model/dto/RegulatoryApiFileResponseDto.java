package io.github.gracegrc.regulatoryingestionservice.service.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.IngestionStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RegulatoryApiFileResponseDto(
		UUID id,
		UUID frameworkId,
		String title,
		String sourceUrl,
		String versionLabel,
		LocalDate publicationDate,
		@JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE)
		IngestionStatus ingestionStatus,
		String objectKey,
		String contentType,
		Long sizeBytes,
		String sha256,
		String originalFileName,
		String acquisitionMethod,
		Instant storedAt,
		String storedBy,
		Instant ingestedAt,
		Instant createdAt,
		String createdBy) {
}
