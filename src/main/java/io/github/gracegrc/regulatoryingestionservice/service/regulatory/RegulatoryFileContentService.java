package io.github.gracegrc.regulatoryingestionservice.service.regulatory;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import java.util.UUID;

public interface RegulatoryFileContentService {

	boolean storeContent(UUID id, RegulatoryFileContentRequestDto request);

	RegulatoryFileContentResponseDto findContent(UUID id);

	void deleteFile(UUID id);

}
