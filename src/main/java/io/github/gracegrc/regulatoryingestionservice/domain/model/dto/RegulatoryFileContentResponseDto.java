package io.github.gracegrc.regulatoryingestionservice.domain.model.dto;

import java.io.InputStream;

public record RegulatoryFileContentResponseDto(
		InputStream content,
		String contentType,
		long sizeBytes,
		String sha256,
		String originalFileName) {
}
