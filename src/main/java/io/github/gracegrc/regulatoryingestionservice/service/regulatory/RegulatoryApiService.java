package io.github.gracegrc.regulatoryingestionservice.service.regulatory;

import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiAuthorityRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiAuthorityResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFrameworkResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiReviewStatus;
import java.util.List;
import java.util.UUID;

public interface RegulatoryApiService {

	UUID createAuthority(RegulatoryApiAuthorityRequestDto request);

	List<RegulatoryApiAuthorityResponseDto> findAllAuthorities();

	RegulatoryApiAuthorityResponseDto findAuthorityById(UUID id);

	void deleteAuthority(UUID id);

	UUID createFramework(RegulatoryApiFrameworkRequestDto request);

	List<RegulatoryApiFrameworkResponseDto> findAllFrameworks(UUID authorityId);

	RegulatoryApiFrameworkResponseDto findFrameworkById(UUID id);

	void deleteFramework(UUID id);

	UUID createFile(RegulatoryApiFileRequestDto request);

	List<RegulatoryApiFileResponseDto> findAllFiles(UUID frameworkId);

	RegulatoryApiFileResponseDto findFileById(UUID id);

	RegulatoryApiFileResponseDto storeFileContent(UUID id, RegulatoryApiFileContentRequestDto request);

	void updateFileIngestionStatus(UUID id, RegulatoryApiIngestionStatus status);

	void deleteFile(UUID id);

	UUID createRequirement(RegulatoryApiRequirementRequestDto request);

	List<RegulatoryApiRequirementResponseDto> findAllRequirements(UUID fileId, UUID parentId, RegulatoryApiReviewStatus status);

	RegulatoryApiRequirementResponseDto findRequirementById(UUID id);

	void deleteRequirement(UUID id);

}
