package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryAuthorityRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryAuthorityResponseDto;
import java.util.List;
import java.util.UUID;

public interface RegulatoryAuthorityService {

	UUID create(RegulatoryAuthorityRequestDto request);

	List<RegulatoryAuthorityResponseDto> findAll();

	RegulatoryAuthorityResponseDto findById(UUID id);

	void delete(UUID id);

}
