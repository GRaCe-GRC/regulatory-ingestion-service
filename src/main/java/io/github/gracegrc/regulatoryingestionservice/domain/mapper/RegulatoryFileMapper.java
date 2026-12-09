package io.github.gracegrc.regulatoryingestionservice.domain.mapper;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.IngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import java.io.InputStream;

public final class RegulatoryFileMapper {

	private RegulatoryFileMapper() {
	}

	public static RegulatoryApiFileRequestDto toRegulatoryApiRequest(RegulatoryFileRequestDto request) {
		return new RegulatoryApiFileRequestDto(request.frameworkId(), request.title(), request.sourceUrl(),
				request.versionLabel(), request.publicationDate(), request.createdBy());
	}

	public static RegulatoryFileResponseDto toResponseDto(RegulatoryApiFileResponseDto file) {
		return new RegulatoryFileResponseDto(file.id(), file.frameworkId(), file.title(), file.sourceUrl(),
				file.versionLabel(), file.publicationDate(), toIngestionStatus(file.ingestionStatus()), file.objectKey(),
				file.contentType(), file.sizeBytes(), file.sha256(), file.originalFileName(), file.acquisitionMethod(),
				file.storedAt(), file.storedBy(), file.ingestedAt(), file.createdAt(), file.createdBy());
	}

	public static RegulatoryFileContentResponseDto toContentResponseDto(RegulatoryApiFileResponseDto file,
			InputStream content) {
		return new RegulatoryFileContentResponseDto(content, file.contentType(), file.sizeBytes(), file.sha256(),
				file.originalFileName());
	}

	public static IngestionStatus toIngestionStatus(RegulatoryApiIngestionStatus status) {
		return status != null ? IngestionStatus.valueOf(status.name()) : null;
	}

}
