package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.mapper.RegulatoryFileMapper;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RegulatoryFileServiceImpl implements RegulatoryFileService {

	private final RegulatoryApiService regulatoryApiService;

	public RegulatoryFileServiceImpl(RegulatoryApiService regulatoryApiService) {
		this.regulatoryApiService = regulatoryApiService;
	}

	@Override
	public UUID create(RegulatoryFileRequestDto request) {
		return regulatoryApiService.createFile(RegulatoryFileMapper.toRegulatoryApiRequest(request));
	}

	@Override
	public List<RegulatoryFileResponseDto> findAll(UUID frameworkId) {
		return regulatoryApiService.findAllFiles(frameworkId)
			.stream()
			.map(RegulatoryFileMapper::toResponseDto)
			.toList();
	}

	@Override
	public RegulatoryFileResponseDto findById(UUID id) {
		return RegulatoryFileMapper.toResponseDto(regulatoryApiService.findFileById(id));
	}

}
