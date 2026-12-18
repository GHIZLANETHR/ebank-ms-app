package org.ghizlane.ebankbot.credit;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * Accès aux outils MCP du credit-service. Toute demande Telegram passe
 * par ici : le bot ne parle jamais directement à la base de données.
 */
public interface CreditGateway {

    String linkAccount(String chatId, String code);

    SubmittedRequest submit(String chatId, BigDecimal amount, int duration);

    List<RequestView> myRequests(String chatId);

    RequestView status(String chatId, String reference);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SubmittedRequest(String reference, String status, BigDecimal amount, Integer duration, String message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RequestView(String reference, BigDecimal amount, Integer duration, String status,
                       String source, String reason, String submissionDate, String decisionDate) {
    }

    /** Erreur métier renvoyée par l'outil MCP (compte non associé, montant invalide...). */
    class CreditToolException extends RuntimeException {
        public CreditToolException(String message) {
            super(message);
        }
    }

    /** Le credit-service (ou Keycloak) ne répond pas. */
    class CreditServiceUnavailableException extends RuntimeException {
        public CreditServiceUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
