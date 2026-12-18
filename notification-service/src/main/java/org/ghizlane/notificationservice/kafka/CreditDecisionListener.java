package org.ghizlane.notificationservice.kafka;

import org.ghizlane.notificationservice.services.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Consomme les événements de décision. L'offset n'est validé qu'après
 * traitement : si le service est arrêté, les décisions prises entre-temps
 * sont lues à son redémarrage.
 */
@Component
public class CreditDecisionListener {

    private static final Logger log = LoggerFactory.getLogger(CreditDecisionListener.class);

    private final NotificationService service;
    private final JsonMapper jsonMapper;

    public CreditDecisionListener(NotificationService service, JsonMapper jsonMapper) {
        this.service = service;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "${ebank.kafka.topics.decided}", groupId = "${spring.kafka.consumer.group-id}")
    public void onDecision(@Payload String payload,
                           @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        log.info("Événement de décision reçu (clé={})", key);
        CreditDecisionEvent event = jsonMapper.readValue(payload, CreditDecisionEvent.class);
        service.handleDecision(event);
    }
}
