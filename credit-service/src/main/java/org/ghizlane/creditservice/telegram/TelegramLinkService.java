package org.ghizlane.creditservice.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@Transactional
public class TelegramLinkService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_VALIDITY_MINUTES = 10;

    private final TelegramLinkRepository repository;
    private final SecureRandom random = new SecureRandom();
    private final String botUsername;

    public TelegramLinkService(TelegramLinkRepository repository,
                               @Value("${ebank.telegram.bot-username:}") String botUsername) {
        this.repository = repository;
        this.botUsername = botUsername;
    }

    /** Génère (ou régénère) un code d'association pour le client connecté. */
    public TelegramLinkStatusDTO generateCode(String customerSubject, String customerUsername) {
        TelegramLink link = repository.findByCustomerSubject(customerSubject)
                .orElseGet(TelegramLink::new);
        link.setCustomerSubject(customerSubject);
        link.setCustomerUsername(customerUsername);
        link.setLinkCode(newCode());
        link.setCodeExpiresAt(LocalDateTime.now().plusMinutes(CODE_VALIDITY_MINUTES));
        return toStatus(repository.save(link));
    }

    @Transactional(readOnly = true)
    public TelegramLinkStatusDTO status(String customerSubject) {
        return repository.findByCustomerSubject(customerSubject)
                .map(this::toStatus)
                .orElse(new TelegramLinkStatusDTO(false, null, null, null, botUsername));
    }

    public void unlink(String customerSubject) {
        repository.findByCustomerSubject(customerSubject).ifPresent(repository::delete);
    }

    /**
     * Appelé par le chatbot (outil MCP) : associe le chatId au client
     * qui a généré le code. Le code est à usage unique.
     */
    public TelegramLink confirmLink(String chatId, String code) {
        if (chatId == null || chatId.isBlank() || code == null || code.isBlank()) {
            throw new IllegalArgumentException("chatId et code sont obligatoires.");
        }
        TelegramLink link = repository.findByLinkCode(code.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Code d'association invalide."));
        if (link.getCodeExpiresAt() == null || link.getCodeExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Code d'association expiré. Générez-en un nouveau dans l'application.");
        }
        // Un compte Telegram ne peut être lié qu'à un seul client
        repository.findByChatId(chatId)
                .filter(other -> !other.getId().equals(link.getId()))
                .ifPresent(repository::delete);
        repository.flush();

        link.setChatId(chatId);
        link.setLinkedAt(LocalDateTime.now());
        link.setLinkCode(null);
        link.setCodeExpiresAt(null);
        return repository.save(link);
    }

    /** Résout l'identité vérifiée derrière un chatId Telegram. */
    @Transactional(readOnly = true)
    public TelegramLink requireLinked(String chatId) {
        return repository.findByChatId(chatId)
                .filter(l -> l.getLinkedAt() != null)
                .orElseThrow(() -> new IllegalStateException(
                        "Ce compte Telegram n'est pas associé à un client E-Bank. "
                                + "Générez un code dans l'application (menu Telegram) puis envoyez /lier CODE."));
    }

    private String newCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (repository.findByLinkCode(code).isPresent());
        return code;
    }

    private TelegramLinkStatusDTO toStatus(TelegramLink l) {
        boolean codeValid = l.getLinkCode() != null && l.getCodeExpiresAt() != null
                && l.getCodeExpiresAt().isAfter(LocalDateTime.now());
        return new TelegramLinkStatusDTO(
                l.getLinkedAt() != null && l.getChatId() != null,
                l.getLinkedAt(),
                codeValid ? l.getLinkCode() : null,
                codeValid ? l.getCodeExpiresAt() : null,
                botUsername);
    }
}
