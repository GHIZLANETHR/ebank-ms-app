package org.ghizlane.notificationservice;

import org.ghizlane.notificationservice.repositories.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Un même événement reçu plusieurs fois ne crée qu'une seule notification.
 */
@SpringBootTest(properties = "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer")
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = "credit-request-decided")
class NotificationKafkaIdempotenceTests {

    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    NotificationRepository repository;

    @Test
    void replayedEventCreatesOnlyOneNotification() throws Exception {
        String eventId = UUID.randomUUID().toString();
        String reference = "CR-20261218-TEST01";
        String payload = """
                {"eventId":"%s","eventType":"CREDIT_REQUEST_DECIDED","reference":"%s",
                 "customerSubject":"sub-1","customerUsername":"client1","amount":15000,
                 "duration":12,"source":"TELEGRAM","status":"ACCEPTED","reason":"Dossier complet"}
                """.formatted(eventId, reference);

        // Livraison initiale puis deux rejeux du même événement
        for (int i = 0; i < 3; i++) {
            kafkaTemplate.send("credit-request-decided", reference, payload).get();
        }
        // Un autre événement (autre eventId) doit, lui, être traité
        String other = payload.replace(eventId, UUID.randomUUID().toString())
                .replace(reference, "CR-20261218-TEST02");
        kafkaTemplate.send("credit-request-decided", "CR-20261218-TEST02", other).get();

        await().atMost(Duration.ofSeconds(15))
                .until(() -> repository.countByReference("CR-20261218-TEST02") == 1);

        assertThat(repository.countByReference(reference)).isEqualTo(1);
        assertThat(repository.findByCustomerSubjectOrderByCreatedAtDesc("sub-1"))
                .hasSize(2)
                .anySatisfy(n -> assertThat(n.getMessage()).contains("acceptée").contains("Dossier complet"));
    }
}
