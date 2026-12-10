package io.github.gracegrc.regulatoryingestionservice.domain.mapper;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.ReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiReviewStatus;

public final class RegulatoryRequirementMapper {

	private RegulatoryRequirementMapper() {
	}

	public static RegulatoryApiRequirementRequestDto toRegulatoryApiRequest(RegulatoryRequirementRequestDto request) {
		return new RegulatoryApiRequirementRequestDto(request.fileId(), request.parentRequirementId(),
				request.provisionRef(), request.heading(), request.text(), toRegulatoryApiReviewStatus(request.status()),
				request.createdBy());
	}

	public static RegulatoryRequirementResponseDto toResponseDto(RegulatoryApiRequirementResponseDto requirement) {
		return new RegulatoryRequirementResponseDto(requirement.id(), requirement.fileId(),
				requirement.parentRequirementId(), requirement.provisionRef(), requirement.heading(),
				requirement.text(), toReviewStatus(requirement.status()), requirement.reviewedBy(),
				requirement.reviewedAt(), requirement.reviewComment(), requirement.createdAt(),
				requirement.createdBy());
	}

	public static RegulatoryApiReviewStatus toRegulatoryApiReviewStatus(ReviewStatus status) {
		return status != null ? RegulatoryApiReviewStatus.valueOf(status.name()) : null;
	}

	public static ReviewStatus toReviewStatus(RegulatoryApiReviewStatus status) {
		return status != null ? ReviewStatus.valueOf(status.name()) : null;
	}

}
