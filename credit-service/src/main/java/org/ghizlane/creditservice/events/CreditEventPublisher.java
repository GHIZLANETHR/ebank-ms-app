package org.ghizlane.creditservice.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/**
 * Publie les événements sur Kafka APRÈS la validation de la transaction :
 * un événement n'est jamais émis pour une demande qui n'est pas en base.
 */
@Component
public class CreditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final String submittedTopic;
    private final String decidedTopic;

    public CreditEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            JsonMapper jsonMapper,
            @Value("${ebank.kafka.topics.submitted}") String submittedTopic,
            @Value("${ebank.kafka.topics.decided}") String decidedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.submittedTopic = submittedTopic;
        this.decidedTopic = decidedTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {
        String topic = event.eventType() == CreditEventType.CREDIT_REQUEST_SUBMITTED
                ? submittedTopic
                : decidedTopic;
        String payload = jsonMapper.writeValueAsString(event);

        // Clé Kafka = référence : tous les événements d'une demande vont
        // dans la même partition et restent ordonnés.
        kafkaTemplate.send(topic, event.reference(), payload)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        log.error("Échec publication {} pour {} : {}",
                                event.eventType(), event.reference(), error.getMessage());
                    } else {
                        log.info("Événement {} publié ({}, clé={}, eventId={})",
                                event.eventType(), topic, event.reference(), event.eventId());
                    }
                });
    }
}
