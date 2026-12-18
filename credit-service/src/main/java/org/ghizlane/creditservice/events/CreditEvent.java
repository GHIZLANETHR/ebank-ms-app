package org.ghizlane.creditservice.events;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Événement publié sur Kafka. La clé Kafka est la référence de la demande ;
 * eventId est unique et permet aux consommateurs de dédoublonner.
 */
public record CreditEvent(
        String eventId,
        CreditEventType eventType,
        LocalDateTime occurredAt,
        String reference,
        String customerSubject,
        String customerUsername,
        BigDecimal amount,
        Integer duration,
        String source,
        String status,
        String reason,
        LocalDateTime submissionDate,
        LocalDateTime decisionDate
) {
}
