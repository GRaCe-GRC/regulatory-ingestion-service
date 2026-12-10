package io.github.gracegrc.regulatoryingestionservice.domain.controller;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryAuthorityRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryAuthorityResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFrameworkResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.ReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryAuthorityService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFileContentService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFileService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryFrameworkService;
import io.github.gracegrc.regulatoryingestionservice.domain.service.RegulatoryRequirementService;
import jakarta.validation.Valid;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
public class RegulatoryIngestionServiceController {

	private final RegulatoryAuthorityService regulatoryAuthorityService;

	private final RegulatoryFrameworkService regulatoryFrameworkService;

	private final RegulatoryFileService regulatoryFileService;

	private final RegulatoryFileContentService regulatoryFileContentService;

	private final RegulatoryRequirementService regulatoryRequirementService;

	public RegulatoryIngestionServiceController(RegulatoryAuthorityService regulatoryAuthorityService,
			RegulatoryFrameworkService regulatoryFrameworkService, RegulatoryFileService regulatoryFileService,
			RegulatoryFileContentService regulatoryFileContentService,
			RegulatoryRequirementService regulatoryRequirementService) {
		this.regulatoryAuthorityService = regulatoryAuthorityService;
		this.regulatoryFrameworkService = regulatoryFrameworkService;
		this.regulatoryFileService = regulatoryFileService;
		this.regulatoryFileContentService = regulatoryFileContentService;
		this.regulatoryRequirementService = regulatoryRequirementService;
	}

	@PostMapping("/authorities")
	public ResponseEntity<Void> createAuthority(@Valid @RequestBody RegulatoryAuthorityRequestDto request) {
		return created(regulatoryAuthorityService.create(request));
	}

	@GetMapping("/authorities")
	public List<RegulatoryAuthorityResponseDto> findAllAuthorities() {
		return regulatoryAuthorityService.findAll();
	}

	@GetMapping("/authorities/{id}")
	public RegulatoryAuthorityResponseDto findAuthorityById(@PathVariable UUID id) {
		return regulatoryAuthorityService.findById(id);
	}

	@DeleteMapping("/authorities/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteAuthority(@PathVariable UUID id) {
		regulatoryAuthorityService.delete(id);
	}

	@PostMapping("/frameworks")
	public ResponseEntity<Void> createFramework(@Valid @RequestBody RegulatoryFrameworkRequestDto request) {
		return created(regulatoryFrameworkService.create(request));
	}

	@GetMapping("/frameworks")
	public List<RegulatoryFrameworkResponseDto> findAllFrameworks(@RequestParam(required = false) UUID authorityId) {
		return regulatoryFrameworkService.findAll(authorityId);
	}

	@GetMapping("/frameworks/{id}")
	public RegulatoryFrameworkResponseDto findFrameworkById(@PathVariable UUID id) {
		return regulatoryFrameworkService.findById(id);
	}

	@DeleteMapping("/frameworks/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteFramework(@PathVariable UUID id) {
		regulatoryFrameworkService.delete(id);
	}

	@PostMapping("/files")
	public ResponseEntity<Void> createFile(@Valid @RequestBody RegulatoryFileRequestDto request) {
		return created(regulatoryFileService.create(request));
	}

	@GetMapping("/files")
	public List<RegulatoryFileResponseDto> findAllFiles(@RequestParam(required = false) UUID frameworkId) {
		return regulatoryFileService.findAll(frameworkId);
	}

	@GetMapping("/files/{id}")
	public RegulatoryFileResponseDto findFileById(@PathVariable UUID id) {
		return regulatoryFileService.findById(id);
	}

	@DeleteMapping("/files/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteFile(@PathVariable UUID id) {
		regulatoryFileContentService.deleteFile(id);
	}

	@PostMapping(path = "/files/{id}/content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Void> storeFileContent(@PathVariable UUID id,
			@Valid @ModelAttribute RegulatoryFileContentRequestDto request) {
		if (!regulatoryFileContentService.storeContent(id, request)) {
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().build().toUri()).build();
	}

	@GetMapping("/files/{id}/content")
	public ResponseEntity<InputStreamResource> findFileContent(@PathVariable UUID id) {
		RegulatoryFileContentResponseDto content = regulatoryFileContentService.findContent(id);
		return ResponseEntity.ok()
			.contentType(MediaType.parseMediaType(content.contentType()))
			.contentLength(content.sizeBytes())
			.eTag(content.sha256())
			.headers(headers -> headers.setContentDisposition(
					ContentDisposition.attachment().filename(content.originalFileName(), StandardCharsets.UTF_8).build()))
			.body(new InputStreamResource(content.content()));
	}

	@PostMapping("/requirements")
	public ResponseEntity<Void> createRequirement(@Valid @RequestBody RegulatoryRequirementRequestDto request) {
		return created(regulatoryRequirementService.create(request));
	}

	@GetMapping("/requirements")
	public List<RegulatoryRequirementResponseDto> findAllRequirements(@RequestParam(required = false) UUID fileId,
			@RequestParam(required = false) UUID parentId, @RequestParam(required = false) ReviewStatus status) {
		return regulatoryRequirementService.findAll(fileId, parentId, status);
	}

	@GetMapping("/requirements/{id}")
	public RegulatoryRequirementResponseDto findRequirementById(@PathVariable UUID id) {
		return regulatoryRequirementService.findById(id);
	}

	@DeleteMapping("/requirements/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteRequirement(@PathVariable UUID id) {
		regulatoryRequirementService.delete(id);
	}

	private static ResponseEntity<Void> created(UUID id) {
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri();
		return ResponseEntity.created(location).build();
	}

}
