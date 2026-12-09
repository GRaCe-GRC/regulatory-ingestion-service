package io.github.gracegrc.regulatoryingestionservice.service.messaging;

import io.github.gracegrc.regulatoryingestionservice.service.model.event.RegulationIngestedEvent;

public interface SnsRegulationIngestedPublisherService {

	String publish(RegulationIngestedEvent event);

}
