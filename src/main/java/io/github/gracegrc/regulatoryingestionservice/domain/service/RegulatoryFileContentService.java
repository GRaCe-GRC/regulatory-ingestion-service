package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import java.util.UUID;

public interface RegulatoryFileContentService {

	boolean storeContent(UUID id, RegulatoryFileContentRequestDto request);

	RegulatoryFileContentResponseDto findContent(UUID id);

	void deleteFile(UUID id);

}
