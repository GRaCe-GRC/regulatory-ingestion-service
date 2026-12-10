package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.mapper.RegulatoryAuthorityMapper;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryAuthorityRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryAuthorityResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RegulatoryAuthorityServiceImpl implements RegulatoryAuthorityService {

	private final RegulatoryApiService regulatoryApiService;

	public RegulatoryAuthorityServiceImpl(RegulatoryApiService regulatoryApiService) {
		this.regulatoryApiService = regulatoryApiService;
	}

	@Override
	public UUID create(RegulatoryAuthorityRequestDto request) {
		return regulatoryApiService.createAuthority(RegulatoryAuthorityMapper.toRegulatoryApiRequest(request));
	}

	@Override
	public List<RegulatoryAuthorityResponseDto> findAll() {
		return regulatoryApiService.findAllAuthorities()
			.stream()
			.map(RegulatoryAuthorityMapper::toResponseDto)
			.toList();
	}

	@Override
	public RegulatoryAuthorityResponseDto findById(UUID id) {
		return RegulatoryAuthorityMapper.toResponseDto(regulatoryApiService.findAuthorityById(id));
	}

	@Override
	public void delete(UUID id) {
		regulatoryApiService.deleteAuthority(id);
	}

}
