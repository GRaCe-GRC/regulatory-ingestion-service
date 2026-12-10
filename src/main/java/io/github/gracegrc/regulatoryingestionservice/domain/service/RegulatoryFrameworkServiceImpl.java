package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.mapper.RegulatoryFrameworkMapper;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RegulatoryFrameworkServiceImpl implements RegulatoryFrameworkService {

	private final RegulatoryApiService regulatoryApiService;

	public RegulatoryFrameworkServiceImpl(RegulatoryApiService regulatoryApiService) {
		this.regulatoryApiService = regulatoryApiService;
	}

	@Override
	public UUID create(RegulatoryFrameworkRequestDto request) {
		return regulatoryApiService.createFramework(RegulatoryFrameworkMapper.toRegulatoryApiRequest(request));
	}

	@Override
	public List<RegulatoryFrameworkResponseDto> findAll(UUID authorityId) {
		return regulatoryApiService.findAllFrameworks(authorityId)
			.stream()
			.map(RegulatoryFrameworkMapper::toResponseDto)
			.toList();
	}

	@Override
	public RegulatoryFrameworkResponseDto findById(UUID id) {
		return RegulatoryFrameworkMapper.toResponseDto(regulatoryApiService.findFrameworkById(id));
	}

	@Override
	public void delete(UUID id) {
		regulatoryApiService.deleteFramework(id);
	}

}
