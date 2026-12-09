package io.github.gracegrc.regulatoryingestionservice.domain.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record RegulatoryFileContentRequestDto(
		@NotNull MultipartFile file,
		@NotBlank @Size(max = 255) String storedBy) {
}
