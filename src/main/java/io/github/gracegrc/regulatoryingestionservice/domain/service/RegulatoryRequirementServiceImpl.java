package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.mapper.RegulatoryRequirementMapper;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.ReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.UnknownReviewStatusException;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RegulatoryRequirementServiceImpl implements RegulatoryRequirementService {

	private final RegulatoryApiService regulatoryApiService;

	public RegulatoryRequirementServiceImpl(RegulatoryApiService regulatoryApiService) {
		this.regulatoryApiService = regulatoryApiService;
	}

	@Override
	public UUID create(RegulatoryRequirementRequestDto request) {
		rejectUnknown(request.status());
		return regulatoryApiService.createRequirement(RegulatoryRequirementMapper.toRegulatoryApiRequest(request));
	}

	@Override
	public List<RegulatoryRequirementResponseDto> findAll(UUID fileId, UUID parentId, ReviewStatus status) {
		rejectUnknown(status);
		return regulatoryApiService
			.findAllRequirements(fileId, parentId, RegulatoryRequirementMapper.toRegulatoryApiReviewStatus(status))
			.stream()
			.map(RegulatoryRequirementMapper::toResponseDto)
			.toList();
	}

	@Override
	public RegulatoryRequirementResponseDto findById(UUID id) {
		return RegulatoryRequirementMapper.toResponseDto(regulatoryApiService.findRequirementById(id));
	}

	@Override
	public void delete(UUID id) {
		regulatoryApiService.deleteRequirement(id);
	}

	private static void rejectUnknown(ReviewStatus status) {
		if (status == ReviewStatus.UNKNOWN) {
			throw new UnknownReviewStatusException("status");
		}
	}

}
