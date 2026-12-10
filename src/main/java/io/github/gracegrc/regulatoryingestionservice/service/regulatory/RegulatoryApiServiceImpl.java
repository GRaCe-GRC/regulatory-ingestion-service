package io.github.gracegrc.regulatoryingestionservice.service.regulatory;

import io.github.gracegrc.regulatoryingestionservice.boot.client.RegulatoryApiClient;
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
import org.springframework.stereotype.Service;

@Service
public class RegulatoryApiServiceImpl implements RegulatoryApiService {

	private final RegulatoryApiClient regulatoryApiClient;

	public RegulatoryApiServiceImpl(RegulatoryApiClient regulatoryApiClient) {
		this.regulatoryApiClient = regulatoryApiClient;
	}

	@Override
	public UUID createAuthority(RegulatoryApiAuthorityRequestDto request) {
		return regulatoryApiClient.createAuthority(request);
	}

	@Override
	public List<RegulatoryApiAuthorityResponseDto> findAllAuthorities() {
		return regulatoryApiClient.findAllAuthorities();
	}

	@Override
	public RegulatoryApiAuthorityResponseDto findAuthorityById(UUID id) {
		return regulatoryApiClient.findAuthorityById(id);
	}

	@Override
	public void deleteAuthority(UUID id) {
		regulatoryApiClient.deleteAuthority(id);
	}

	@Override
	public UUID createFramework(RegulatoryApiFrameworkRequestDto request) {
		return regulatoryApiClient.createFramework(request);
	}

	@Override
	public List<RegulatoryApiFrameworkResponseDto> findAllFrameworks(UUID authorityId) {
		return regulatoryApiClient.findAllFrameworks(authorityId);
	}

	@Override
	public RegulatoryApiFrameworkResponseDto findFrameworkById(UUID id) {
		return regulatoryApiClient.findFrameworkById(id);
	}

	@Override
	public void deleteFramework(UUID id) {
		regulatoryApiClient.deleteFramework(id);
	}

	@Override
	public UUID createFile(RegulatoryApiFileRequestDto request) {
		return regulatoryApiClient.createFile(request);
	}

	@Override
	public List<RegulatoryApiFileResponseDto> findAllFiles(UUID frameworkId) {
		return regulatoryApiClient.findAllFiles(frameworkId);
	}

	@Override
	public RegulatoryApiFileResponseDto findFileById(UUID id) {
		return regulatoryApiClient.findFileById(id);
	}

	@Override
	public RegulatoryApiFileResponseDto storeFileContent(UUID id, RegulatoryApiFileContentRequestDto request) {
		return regulatoryApiClient.storeFileContent(id, request);
	}

	@Override
	public void updateFileIngestionStatus(UUID id, RegulatoryApiIngestionStatus status) {
		regulatoryApiClient.updateFileIngestionStatus(id, status);
	}

	@Override
	public void deleteFile(UUID id) {
		regulatoryApiClient.deleteFile(id);
	}

	@Override
	public UUID createRequirement(RegulatoryApiRequirementRequestDto request) {
		return regulatoryApiClient.createRequirement(request);
	}

	@Override
	public List<RegulatoryApiRequirementResponseDto> findAllRequirements(UUID fileId, UUID parentId, RegulatoryApiReviewStatus status) {
		return regulatoryApiClient.findAllRequirements(fileId, parentId, status);
	}

	@Override
	public RegulatoryApiRequirementResponseDto findRequirementById(UUID id) {
		return regulatoryApiClient.findRequirementById(id);
	}

	@Override
	public void deleteRequirement(UUID id) {
		regulatoryApiClient.deleteRequirement(id);
	}

}
