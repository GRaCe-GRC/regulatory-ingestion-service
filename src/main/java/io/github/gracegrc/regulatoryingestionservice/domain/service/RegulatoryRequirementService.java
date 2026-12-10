package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementResponseDto;
import java.util.List;
import java.util.UUID;

public interface RegulatoryRequirementService {

	UUID create(RegulatoryRequirementRequestDto request);

	List<RegulatoryRequirementResponseDto> findAll(UUID fileId, UUID parentId);

	RegulatoryRequirementResponseDto findById(UUID id);

	void delete(UUID id);

}
