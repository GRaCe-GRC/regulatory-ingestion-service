package io.github.gracegrc.regulatoryingestionservice.boot.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.json.JsonAssert;
import org.springframework.test.json.JsonCompareMode;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.NotFoundException;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class SnsRegulationIngestedPublisherClientTest {

	private static final String TOPIC_ARN = "arn:aws:sns:us-east-1:000000000000:regulation-ingested";

	private static final UUID EVENT_ID = UUID.fromString("6f1d0c0e-9b0e-4c55-8f5a-3f2b2c1d4e5f");

	private static final UUID FILE_ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final UUID FRAMEWORK_ID = UUID.fromString("8b1e4c2a-5f3d-4a7e-b9c6-1d2e3f4a5b60");

	private static final String SHA256 = "b2afb475952990a9b62d9fc2969c9c67255463c5303ab993c8a9ad1ae6194622";

	private static final String OBJECT_KEY = "files/" + FILE_ID + "/" + SHA256 + ".pdf";

	private static final RegulationIngestedEvent EVENT = new RegulationIngestedEvent(EVENT_ID, "RegulationIngested", 1,
			Instant.parse("2026-12-09T10:15:30Z"), FILE_ID, FRAMEWORK_ID, "grace-grc-regulatory-files", OBJECT_KEY,
			"application/pdf", 590L, SHA256, "crr.pdf", "UPLOAD");

	@Mock
	private SnsClient snsClient;

	@Captor
	private ArgumentCaptor<PublishRequest> publishRequest;

	private SnsRegulationIngestedPublisherClient snsRegulationIngestedPublisherClient;

	@BeforeEach
	void createClient() {
		snsRegulationIngestedPublisherClient = new SnsRegulationIngestedPublisherClient(snsClient,
				JsonMapper.builder().build(), TOPIC_ARN);
	}

	@Test
	void publishSendsTheEventAsJsonToTheTopicWithItsTypeAsAnAttribute() {
		given(snsClient.publish(publishRequest.capture()))
			.willReturn(PublishResponse.builder().messageId("message-1").build());

		assertThat(snsRegulationIngestedPublisherClient.publish(EVENT)).isEqualTo("message-1");

		PublishRequest request = publishRequest.getValue();
		assertThat(request.topicArn()).isEqualTo(TOPIC_ARN);
		assertThat(request.messageAttributes()).isEqualTo(Map.of("eventType",
				MessageAttributeValue.builder().dataType("String").stringValue("RegulationIngested").build()));
		JsonAssert.comparator(JsonCompareMode.STRICT)
			.assertIsMatch("{\"eventId\":\"" + EVENT_ID + "\",\"eventType\":\"RegulationIngested\","
					+ "\"eventVersion\":1,\"occurredAt\":\"2026-12-09T10:15:30Z\",\"fileId\":\"" + FILE_ID + "\","
					+ "\"frameworkId\":\"" + FRAMEWORK_ID + "\",\"bucket\":\"grace-grc-regulatory-files\","
					+ "\"objectKey\":\"" + OBJECT_KEY + "\",\"contentType\":\"application/pdf\",\"sizeBytes\":590,"
					+ "\"sha256\":\"" + SHA256 + "\",\"originalFileName\":\"crr.pdf\",\"acquisitionMethod\":\"UPLOAD\"}",
					request.message());
	}

	@Test
	void publishToAMissingTopicKeepsTheFailure() {
		NotFoundException failure = NotFoundException.builder().message("Topic does not exist").build();
		given(snsClient.publish(any(PublishRequest.class))).willThrow(failure);

		assertThatThrownBy(() -> snsRegulationIngestedPublisherClient.publish(EVENT)).isSameAs(failure);
	}

}
