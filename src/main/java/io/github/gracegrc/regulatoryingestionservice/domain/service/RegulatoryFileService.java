package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileResponseDto;
import java.util.List;
import java.util.UUID;

public interface RegulatoryFileService {

	UUID create(RegulatoryFileRequestDto request);

	List<RegulatoryFileResponseDto> findAll(UUID frameworkId);

	RegulatoryFileResponseDto findById(UUID id);

}
