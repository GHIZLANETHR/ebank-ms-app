package org.ghizlane.notificationservice.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Vue locale de l'événement publié par credit-service.
 * Les champs inconnus sont ignorés : les deux services restent découplés.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreditDecisionEvent(
        String eventId,
        String eventType,
        String reference,
        String customerSubject,
        String customerUsername,
        BigDecimal amount,
        Integer duration,
        String status,
        String reason
) {
}
