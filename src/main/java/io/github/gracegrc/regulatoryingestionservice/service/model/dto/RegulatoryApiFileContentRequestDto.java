package io.github.gracegrc.regulatoryingestionservice.service.model.dto;

public record RegulatoryApiFileContentRequestDto(
		String objectKey,
		String contentType,
		Long sizeBytes,
		String sha256,
		String originalFileName,
		String acquisitionMethod,
		String storedBy) {
}
