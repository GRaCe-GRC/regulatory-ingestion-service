package io.github.gracegrc.regulatoryingestionservice.domain.controller;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.ReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.EmptyFileException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasNoContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileHasOtherContentException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileNotAnnouncedException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.FileTooLargeException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.NotAPdfException;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.UnknownReviewStatusException;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.S3RegulatoryFilesStorageException;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.util.unit.DataSize;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.InvalidFormatException;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private final DataSize maxFileSize;

	public ApiExceptionHandler(@Value("${ingestion.max-file-size}") DataSize maxFileSize) {
		this.maxFileSize = maxFileSize;
	}

	@ExceptionHandler(EmptyFileException.class)
	public ProblemDetail handleEmptyFile(EmptyFileException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request content.");
		problem.setProperty("errors", Map.of("file", ex.getMessage()));
		return problem;
	}

	@ExceptionHandler(UnknownReviewStatusException.class)
	public ProblemDetail handleUnknownReviewStatus(UnknownReviewStatusException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request content.");
		problem.setProperty("errors", Map.of(ex.getField(), "must be one of " + knownValues(ReviewStatus.class)));
		return problem;
	}

	@ExceptionHandler(FileHasNoContentException.class)
	public ProblemDetail handleFileHasNoContent(FileHasNoContentException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(FileHasOtherContentException.class)
	public ProblemDetail handleFileHasOtherContent(FileHasOtherContentException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(FileTooLargeException.class)
	public ProblemDetail handleFileTooLarge(FileTooLargeException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, ex.getMessage());
	}

	@ExceptionHandler(NotAPdfException.class)
	public ProblemDetail handleNotAPdf(NotAPdfException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage());
	}

	@ExceptionHandler(S3RegulatoryFilesStorageException.class)
	public ResponseEntity<Object> handleStorageFailure(S3RegulatoryFilesStorageException ex) {
		return badGateway("S3 failed: " + ex.getMessage());
	}

	@ExceptionHandler(FileNotAnnouncedException.class)
	public ResponseEntity<Object> handleFileNotAnnounced(FileNotAnnouncedException ex) {
		return badGateway(ex.getMessage());
	}

	@ExceptionHandler(RestClientResponseException.class)
	public ResponseEntity<Object> handleRegulatoryApiResponse(RestClientResponseException ex) {
		if (!ex.getStatusCode().is4xxClientError()) {
			return badGateway("The Regulatory API returned " + ex.getStatusCode().value());
		}
		HttpHeaders headers = new HttpHeaders();
		MediaType contentType = ex.getResponseHeaders() != null ? ex.getResponseHeaders().getContentType() : null;
		if (contentType != null) {
			headers.setContentType(contentType);
		}
		return new ResponseEntity<>(ex.getResponseBodyAsByteArray(), headers, ex.getStatusCode());
	}

	@ExceptionHandler(ResourceAccessException.class)
	public ResponseEntity<Object> handleRegulatoryApiUnavailable(ResourceAccessException ex) {
		return badGateway("The Regulatory API is unavailable");
	}

	@ExceptionHandler(RestClientException.class)
	public ResponseEntity<Object> handleRegulatoryApiInvalidResponse(RestClientException ex) {
		return badGateway(ex.getMessage());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = ex.getBody();
		Map<String, String> errors = ex.getBindingResult()
			.getFieldErrors()
			.stream()
			.collect(Collectors.toMap(FieldError::getField, error -> String.valueOf(error.getDefaultMessage()),
					(first, second) -> first));
		problem.setProperty("errors", errors);
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ResponseEntity<Object> response = super.handleHttpMessageNotReadable(ex, headers, status, request);
		if (ex.getCause() instanceof InvalidFormatException invalid && invalid.getTargetType() != null
				&& invalid.getTargetType().isEnum() && !invalid.getPath().isEmpty() && response != null
				&& response.getBody() instanceof ProblemDetail problem) {
			String field = invalid.getPath().getLast().getPropertyName();
			problem.setProperty("errors", Map.of(field, "must be one of " + knownValues(invalid.getTargetType())));
		}
		return response;
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		ResponseEntity<Object> response = super.handleTypeMismatch(ex, headers, status, request);
		if (ex instanceof MethodArgumentTypeMismatchException mismatch && mismatch.getRequiredType() != null
				&& mismatch.getRequiredType().isEnum() && response != null
				&& response.getBody() instanceof ProblemDetail problem) {
			problem.setProperty("errors",
					Map.of(mismatch.getName(), "must be one of " + knownValues(mismatch.getRequiredType())));
		}
		return response;
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
				new FileTooLargeException(maxFileSize).getMessage());
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	private static String knownValues(Class<?> type) {
		return Arrays.stream(type.getEnumConstants())
			.map(constant -> (Enum<?>) constant)
			.filter(constant -> !isDefaultValue(type, constant))
			.map(Enum::name)
			.collect(Collectors.joining(", "));
	}

	private static boolean isDefaultValue(Class<?> type, Enum<?> constant) {
		try {
			return type.getField(constant.name()).isAnnotationPresent(JsonEnumDefaultValue.class);
		}
		catch (NoSuchFieldException ex) {
			return false;
		}
	}

	private ResponseEntity<Object> badGateway(String detail) {
		return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
			.body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, detail));
	}

}
