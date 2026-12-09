package io.github.gracegrc.regulatoryingestionservice.service.messaging;

import io.github.gracegrc.regulatoryingestionservice.boot.client.SnsRegulationIngestedPublisherClient;
import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;
import io.github.gracegrc.regulatoryingestionservice.service.model.exception.SnsRegulationIngestedPublishException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;

@Service
public class SnsRegulationIngestedPublisherServiceImpl implements SnsRegulationIngestedPublisherService {

	private static final Logger log = LoggerFactory.getLogger(SnsRegulationIngestedPublisherServiceImpl.class);

	private final SnsRegulationIngestedPublisherClient snsRegulationIngestedPublisherClient;

	public SnsRegulationIngestedPublisherServiceImpl(
			SnsRegulationIngestedPublisherClient snsRegulationIngestedPublisherClient) {
		this.snsRegulationIngestedPublisherClient = snsRegulationIngestedPublisherClient;
	}

	@Override
	public String publish(RegulationIngestedEvent event) {
		try {
			return snsRegulationIngestedPublisherClient.publish(event);
		}
		catch (SdkException ex) {
			log.warn("Could not publish RegulationIngested for file {}", event.fileId(), ex);
			throw new SnsRegulationIngestedPublishException(ex);
		}
	}

}
