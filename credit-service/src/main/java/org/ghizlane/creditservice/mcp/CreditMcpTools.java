package org.ghizlane.creditservice.mcp;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.ghizlane.creditservice.dto.CreateCreditRequestDTO;
import org.ghizlane.creditservice.dto.CreditRequestResponseDTO;
import org.ghizlane.creditservice.enums.CreditRequestSource;
import org.ghizlane.creditservice.services.CreditRequestService;
import org.ghizlane.creditservice.telegram.TelegramLink;
import org.ghizlane.creditservice.telegram.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Outils MCP exposés au chatbot Telegram. L'accès au endpoint MCP est
 * réservé au client Keycloak du bot (rôle TELEGRAM_BOT) ; l'identité du
 * client est toujours déduite de l'association Telegram vérifiée, jamais
 * d'un identifiant fourni librement.
 */
@Component
public class CreditMcpTools {

    private final CreditRequestService creditService;
    private final TelegramLinkService linkService;
    private final Validator validator;

    public CreditMcpTools(CreditRequestService creditService,
                          TelegramLinkService linkService,
                          Validator validator) {
        this.creditService = creditService;
        this.linkService = linkService;
        this.validator = validator;
    }

    public record LinkResult(boolean linked, String username, String message) {
    }

    public record SubmitResult(String reference, String status, BigDecimal amount,
                               Integer duration, String message) {
    }

    @McpTool(name = "linkTelegramAccount",
            description = "Associer un compte Telegram à un client E-Bank à l'aide du code "
                    + "à usage unique généré dans l'application Angular.")
    public LinkResult linkTelegramAccount(
            @McpToolParam(description = "Identifiant du chat Telegram", required = true) String chatId,
            @McpToolParam(description = "Code d'association à 6 caractères", required = true) String code) {
        TelegramLink link = linkService.confirmLink(chatId, code);
        return new LinkResult(true, link.getCustomerUsername(),
                "Compte Telegram associé au client " + link.getCustomerUsername() + ".");
    }

    @McpTool(name = "submitCreditRequest",
            description = "Déposer une demande de crédit pour le client associé à ce chat Telegram. "
                    + "À n'appeler qu'après confirmation explicite du client.")
    public SubmitResult submitCreditRequest(
            @McpToolParam(description = "Identifiant du chat Telegram", required = true) String chatId,
            @McpToolParam(description = "Montant demandé en MAD (minimum 1000)", required = true) BigDecimal amount,
            @McpToolParam(description = "Durée en mois (1 à 60)", required = true) Integer duration) {

        TelegramLink link = linkService.requireLinked(chatId);

        CreateCreditRequestDTO dto = new CreateCreditRequestDTO();
        dto.setAmount(amount);
        dto.setDuration(duration);
        // Mêmes règles de validation que pour le canal Angular
        Set<ConstraintViolation<CreateCreditRequestDTO>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", ")));
        }

        CreditRequestResponseDTO created = creditService.createRequest(
                dto, link.getCustomerSubject(), link.getCustomerUsername(), CreditRequestSource.TELEGRAM);

        return new SubmitResult(created.getReference(), created.getStatus().name(),
                created.getAmount(), created.getDuration(),
                "Demande enregistrée avec la référence " + created.getReference() + ".");
    }

    @McpTool(name = "getMyCreditRequests",
            description = "Lister les demandes de crédit du client associé à ce chat Telegram, avec leur statut.")
    public List<CreditRequestResponseDTO> getMyCreditRequests(
            @McpToolParam(description = "Identifiant du chat Telegram", required = true) String chatId) {
        TelegramLink link = linkService.requireLinked(chatId);
        return creditService.getMyRequests(link.getCustomerSubject());
    }

    @McpTool(name = "getCreditRequestStatus",
            description = "Consulter le statut d'une demande de crédit du client associé à ce chat Telegram.")
    public CreditRequestResponseDTO getCreditRequestStatus(
            @McpToolParam(description = "Identifiant du chat Telegram", required = true) String chatId,
            @McpToolParam(description = "Référence de la demande, ex. CR-20261218-ABC123", required = true) String reference) {
        TelegramLink link = linkService.requireLinked(chatId);
        return creditService.getByReference(reference.trim().toUpperCase(), link.getCustomerSubject(), false);
    }
}
