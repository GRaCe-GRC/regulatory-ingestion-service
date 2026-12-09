package io.github.gracegrc.regulatoryingestionservice.service.regulatory;

import io.github.gracegrc.regulatoryingestionservice.boot.client.RegulatoryApiClient;
import io.github.gracegrc.regulatoryingestionservice.domain.mapper.RegulatoryFileMapper;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryFileContentResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.EmptyFileException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasNoContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileTooLargeException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.NotAPdfException;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileContentRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiFileResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.storage.S3RegulatoryFilesStorageService;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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
import software.amazon.awssdk.core.exception.SdkException;

@Service
public class RegulatoryFileContentServiceImpl implements RegulatoryFileContentService {

	private static final Logger log = LoggerFactory.getLogger(RegulatoryFileContentServiceImpl.class);

	private static final byte[] PDF_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);

	private static final String UPLOAD = "UPLOAD";

	private final RegulatoryApiClient regulatoryApiClient;

	private final S3RegulatoryFilesStorageService s3RegulatoryFilesStorageService;

	private final DataSize maxFileSize;

	public RegulatoryFileContentServiceImpl(RegulatoryApiClient regulatoryApiClient,
			S3RegulatoryFilesStorageService s3RegulatoryFilesStorageService,
			@Value("${ingestion.max-file-size}") DataSize maxFileSize) {
		this.regulatoryApiClient = regulatoryApiClient;
		this.s3RegulatoryFilesStorageService = s3RegulatoryFilesStorageService;
		this.maxFileSize = maxFileSize;
	}

	@Override
	public boolean storeContent(UUID id, RegulatoryFileContentRequestDto request) {
		MultipartFile file = request.file();
		checkPart(file);
		Digest digest = digest(file);
		RegulatoryApiFileResponseDto stored = regulatoryApiClient.findFileById(id);
		if (stored.sha256() != null) {
			if (stored.sha256().equals(digest.sha256())) {
				return false;
			}
			throw new FileHasOtherContentException(id);
		}
		String objectKey = "files/" + id + "/" + digest.sha256() + ".pdf";
		s3RegulatoryFilesStorageService.put(objectKey, MediaType.APPLICATION_PDF_VALUE, digest.sizeBytes(),
				digest.sha256(), file);
		try {
			regulatoryApiClient.storeFileContent(id,
					new RegulatoryApiFileContentRequestDto(objectKey, MediaType.APPLICATION_PDF_VALUE,
							digest.sizeBytes(), digest.sha256(), originalFileName(id, file), UPLOAD,
							request.storedBy()));
		}
		catch (HttpClientErrorException ex) {
			deleteObject(objectKey);
			throw ex;
		}
		return true;
	}

	@Override
	public RegulatoryFileContentResponseDto findContent(UUID id) {
		RegulatoryApiFileResponseDto file = regulatoryApiClient.findFileById(id);
		if (file.objectKey() == null) {
			throw new FileHasNoContentException(id);
		}
		return RegulatoryFileMapper.toContentResponseDto(file, s3RegulatoryFilesStorageService.get(file.objectKey()));
	}

	@Override
	public void deleteFile(UUID id) {
		RegulatoryApiFileResponseDto file = regulatoryApiClient.findFileById(id);
		regulatoryApiClient.deleteFile(id);
		if (file.objectKey() != null) {
			deleteObject(file.objectKey());
		}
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
		catch (SdkException ex) {
			log.warn("Could not delete the S3 object {}", objectKey, ex);
		}
	}

	private record Digest(String sha256, long sizeBytes) {
	}

}
