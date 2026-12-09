package io.github.gracegrc.regulatoryingestionservice.domain.service;

import io.github.gracegrc.regulatoryingestionservice.domain.mapper.RegulatoryFileMapper;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.EmptyFileException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasNoContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileNotAnnouncedException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileTooLargeException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.NotAPdfException;
import io.github.gracegrc.regulatoryingestionservice.service.messaging.SnsRegulationIngestedPublisherService;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiIngestionStatus;
import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.S3RegulatoryFilesStorageException;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.SnsRegulationIngestedPublishException;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import io.github.gracegrc.regulatoryingestionservice.service.storage.S3RegulatoryFilesStorageService;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RegulatoryFileContentServiceImpl implements RegulatoryFileContentService {

	private static final Logger log = LoggerFactory.getLogger(RegulatoryFileContentServiceImpl.class);

	private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);

	private static final String UPLOAD = "UPLOAD";

	private static final String REGULATION_INGESTED = "RegulationIngested";

	private static final int REGULATION_INGESTED_VERSION = 1;

	private final RegulatoryApiService regulatoryApiService;

	private final S3RegulatoryFilesStorageService s3RegulatoryFilesStorageService;

	private final SnsRegulationIngestedPublisherService snsRegulationIngestedPublisherService;

	private final DataSize maxFileSize;

	private final String bucket;

	public RegulatoryFileContentServiceImpl(RegulatoryApiService regulatoryApiService,
			S3RegulatoryFilesStorageService s3RegulatoryFilesStorageService,
			SnsRegulationIngestedPublisherService snsRegulationIngestedPublisherService,
			@Value("${ingestion.max-file-size}") DataSize maxFileSize,
			@Value("${regulatory-files.bucket}") String bucket) {
		this.regulatoryApiService = regulatoryApiService;
		this.s3RegulatoryFilesStorageService = s3RegulatoryFilesStorageService;
		this.snsRegulationIngestedPublisherService = snsRegulationIngestedPublisherService;
		this.maxFileSize = maxFileSize;
		this.bucket = bucket;
	}

	@Override
	public boolean storeContent(UUID id, RegulatoryFileContentRequestDto request) {
		MultipartFile file = request.file();
		checkPart(file);
		Digest digest = digest(file);
		RegulatoryApiFileResponseDto stored = regulatoryApiService.findRegulatoryApiFile(id);
		if (stored.sha256() != null) {
			if (stored.sha256().equals(digest.sha256())) {
				announceIfStored(stored);
				return false;
			}
			throw new FileHasOtherContentException(id);
		}
		String objectKey = "files/" + id + "/" + digest.sha256() + ".pdf";
		s3RegulatoryFilesStorageService.put(objectKey, MediaType.APPLICATION_PDF_VALUE, digest.sizeBytes(),
				digest.sha256(), file);
		RegulatoryApiFileResponseDto recorded;
		try {
			recorded = regulatoryApiService.storeFileContent(id,
					new RegulatoryApiFileContentRequestDto(objectKey, MediaType.APPLICATION_PDF_VALUE,
							digest.sizeBytes(), digest.sha256(), originalFileName(id, file), UPLOAD,
							request.storedBy()));
		}
		catch (HttpClientErrorException ex) {
			deleteObject(objectKey);
			throw ex;
		}
		announceIfStored(recorded);
		return true;
	}

	@Override
	public RegulatoryFileContentResponseDto findContent(UUID id) {
		RegulatoryApiFileResponseDto file = regulatoryApiService.findRegulatoryApiFile(id);
		if (file.objectKey() == null) {
			throw new FileHasNoContentException(id);
		}
		return RegulatoryFileMapper.toContentResponseDto(file, s3RegulatoryFilesStorageService.get(file.objectKey()));
	}

	@Override
	public void deleteFile(UUID id) {
		RegulatoryApiFileResponseDto file = regulatoryApiService.findRegulatoryApiFile(id);
		regulatoryApiService.deleteFile(id);
		if (file.objectKey() != null) {
			deleteObject(file.objectKey());
		}
	}

	private void announceIfStored(RegulatoryApiFileResponseDto file) {
		if (file.ingestionStatus() != RegulatoryApiIngestionStatus.STORED) {
			return;
		}
		try {
			snsRegulationIngestedPublisherService.publish(regulationIngested(file));
		}
		catch (SnsRegulationIngestedPublishException ex) {
			throw new FileNotAnnouncedException(file.id(), ex);
		}
		regulatoryApiService.updateFileIngestionStatus(file.id(), RegulatoryApiIngestionStatus.INGESTED);
	}

	private RegulationIngestedEvent regulationIngested(RegulatoryApiFileResponseDto file) {
		return new RegulationIngestedEvent(UUID.randomUUID(), REGULATION_INGESTED, REGULATION_INGESTED_VERSION,
				Instant.now(), file.id(), file.frameworkId(), bucket, file.objectKey(), file.contentType(),
				file.sizeBytes(), file.sha256(), file.originalFileName(), file.acquisitionMethod());
	}

	private void checkPart(MultipartFile file) {
		if (file.isEmpty()) {
			throw new EmptyFileException();
		}
		if (file.getSize() > maxFileSize.toBytes()) {
			throw new FileTooLargeException(maxFileSize);
		}
		if (!isPdfContentType(file.getContentType())) {
			throw new NotAPdfException();
		}
	}

	private static boolean isPdfContentType(String contentType) {
		try {
			return contentType != null
					&& MediaType.APPLICATION_PDF.equalsTypeAndSubtype(MediaType.parseMediaType(contentType));
		}
		catch (IllegalArgumentException ex) {
			return false;
		}
	}

	private static Digest digest(MultipartFile file) {
		try (DigestInputStream in = new DigestInputStream(file.getInputStream(), sha256())) {
			byte[] header = in.readNBytes(PDF_HEADER.length);
			if (!Arrays.equals(header, PDF_HEADER)) {
				throw new NotAPdfException();
			}
			long sizeBytes = header.length + in.transferTo(OutputStream.nullOutputStream());
			return new Digest(HexFormat.of().formatHex(in.getMessageDigest().digest()), sizeBytes);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static String originalFileName(UUID id, MultipartFile file) {
		String name = StringUtils.getFilename(file.getOriginalFilename());
		return StringUtils.hasText(name) ? name : id + ".pdf";
	}

	private void deleteObject(String objectKey) {
		try {
			s3RegulatoryFilesStorageService.delete(objectKey);
		}
		catch (S3RegulatoryFilesStorageException ex) {
			log.warn("Could not delete the S3 object {}", objectKey, ex);
		}
	}

	private record Digest(String sha256, long sizeBytes) {
	}

}
