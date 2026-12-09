package io.github.gracegrc.regulatoryingestionservice.service.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import io.github.gracegrc.regulatoryingestionservice.boot.client.SnsRegulationIngestedPublisherClient;
import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.SnsRegulationIngestedPublishException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.exception.SdkClientException;

@ExtendWith(MockitoExtension.class)
class SnsRegulationIngestedPublisherServiceImplTest {

	private static final UUID FILE_ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final RegulationIngestedEvent EVENT = new RegulationIngestedEvent(UUID.randomUUID(),
			"RegulationIngested", 1, Instant.parse("2026-12-09T10:15:30Z"), FILE_ID, UUID.randomUUID(),
			"grace-grc-regulatory-files", "files/" + FILE_ID + "/" + "a".repeat(64) + ".pdf", "application/pdf", 590L,
			"a".repeat(64), "crr.pdf", "UPLOAD");

	@Mock
	private SnsRegulationIngestedPublisherClient snsRegulationIngestedPublisherClient;

	@InjectMocks
	private SnsRegulationIngestedPublisherServiceImpl snsRegulationIngestedPublisherService;

	@Test
	void publishReturnsTheMessageId() {
		given(snsRegulationIngestedPublisherClient.publish(EVENT)).willReturn("message-1");

		assertThat(snsRegulationIngestedPublisherService.publish(EVENT)).isEqualTo("message-1");
	}

	@Test
	void publishWhenSnsFailsThrowsItsOwnException() {
		SdkClientException failure = SdkClientException.create("SNS down");
		given(snsRegulationIngestedPublisherClient.publish(EVENT)).willThrow(failure);

		assertThatThrownBy(() -> snsRegulationIngestedPublisherService.publish(EVENT))
			.isInstanceOf(SnsRegulationIngestedPublishException.class)
			.hasMessage("SNS down")
			.hasCause(failure);
	}

}
