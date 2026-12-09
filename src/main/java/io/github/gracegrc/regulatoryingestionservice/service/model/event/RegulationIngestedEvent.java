package io.github.gracegrc.regulatoryingestionservice.service.model.event;

import java.time.Instant;
import java.util.UUID;

public record RegulationIngestedEvent(
		UUID eventId,
		String eventType,
		int eventVersion,
		Instant occurredAt,
		UUID fileId,
		UUID frameworkId,
		String bucket,
		String objectKey,
		String contentType,
		long sizeBytes,
		String sha256,
		String originalFileName,
		String acquisitionMethod) {
}
