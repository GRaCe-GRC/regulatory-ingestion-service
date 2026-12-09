package io.github.gracegrc.regulatoryingestionservice.boot.client;

import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SnsRegulationIngestedPublisherClient {

	private static final String EVENT_TYPE = "eventType";

	private final SnsClient snsClient;

	private final JsonMapper jsonMapper;

	private final String topicArn;

	public SnsRegulationIngestedPublisherClient(SnsClient snsClient, JsonMapper jsonMapper,
			@Value("${regulation-ingested.topic-arn}") String topicArn) {
		this.snsClient = snsClient;
		this.jsonMapper = jsonMapper;
		this.topicArn = topicArn;
	}

	public String publish(RegulationIngestedEvent event) {
		PublishRequest request = PublishRequest.builder()
			.topicArn(topicArn)
			.message(jsonMapper.writeValueAsString(event))
			.messageAttributes(Map.of(EVENT_TYPE,
					MessageAttributeValue.builder().dataType("String").stringValue(event.eventType()).build()))
			.build();
		return snsClient.publish(request).messageId();
	}

}
