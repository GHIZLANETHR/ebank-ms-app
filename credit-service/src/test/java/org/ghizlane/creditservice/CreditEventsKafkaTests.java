package org.ghizlane.creditservice;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.ghizlane.creditservice.dto.CreateCreditRequestDTO;
import org.ghizlane.creditservice.dto.CreditDecisionDTO;
import org.ghizlane.creditservice.dto.CreditRequestResponseDTO;
import org.ghizlane.creditservice.enums.CreditRequestSource;
import org.ghizlane.creditservice.enums.CreditRequestStatus;
import org.ghizlane.creditservice.services.CreditRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie qu'un événement est publié à la création puis à la décision,
 * avec la référence comme clé Kafka et un eventId unique.
 */
@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"credit-request-submitted", "credit-request-decided"})
class CreditEventsKafkaTests {

    @Autowired
    CreditRequestService service;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Test
    void publishesSubmittedThenDecidedEvents() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, "test-group", true);
        props.put("auto.offset.reset", "earliest");
        Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer();
        broker.consumeFromAllEmbeddedTopics(consumer);

        CreateCreditRequestDTO dto = new CreateCreditRequestDTO();
        dto.setAmount(new BigDecimal("20000"));
        dto.setDuration(12);
        CreditRequestResponseDTO created =
                service.createRequest(dto, "sub-1", "client1", CreditRequestSource.TELEGRAM);

        ConsumerRecord<String, String> submitted =
                KafkaTestUtils.getSingleRecord(consumer, "credit-request-submitted", Duration.ofSeconds(10));
        assertThat(submitted.key()).isEqualTo(created.getReference());
        assertThat(submitted.value()).contains("CREDIT_REQUEST_SUBMITTED").contains("TELEGRAM").contains("eventId");

        CreditDecisionDTO decision = new CreditDecisionDTO();
        decision.setStatus(CreditRequestStatus.ACCEPTED);
        decision.setReason("Dossier complet");
        service.makeDecision(created.getReference(), decision);

        ConsumerRecord<String, String> decided =
                KafkaTestUtils.getSingleRecord(consumer, "credit-request-decided", Duration.ofSeconds(10));
        assertThat(decided.key()).isEqualTo(created.getReference());
        assertThat(decided.value()).contains("CREDIT_REQUEST_DECIDED").contains("ACCEPTED");
        consumer.close();
    }
}
