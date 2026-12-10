package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkResponseDto;
import java.util.List;
import java.util.UUID;

public interface RegulatoryFrameworkService {

	UUID create(RegulatoryFrameworkRequestDto request);

	List<RegulatoryFrameworkResponseDto> findAll(UUID authorityId);

	RegulatoryFrameworkResponseDto findById(UUID id);

	void delete(UUID id);

}
