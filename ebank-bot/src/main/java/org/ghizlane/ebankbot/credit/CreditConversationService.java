package org.ghizlane.ebankbot.credit;

import org.ghizlane.ebankbot.credit.CreditGateway.CreditServiceUnavailableException;
import org.ghizlane.ebankbot.credit.CreditGateway.CreditToolException;
import org.ghizlane.ebankbot.credit.CreditGateway.RequestView;
import org.ghizlane.ebankbot.credit.CreditGateway.SubmittedRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parcours de dépôt de crédit dans Telegram :
 * /credit -> montant -> durée -> récapitulatif -> confirmation explicite -> outil MCP.
 *
 * Le brouillon reste en mémoire dans le bot : tant que le client n'a pas
 * répondu « oui », rien n'est envoyé au credit-service. Un échange
 * interrompu (/annuler, « non », inactivité) ne crée donc aucune demande.
 */
@Service
public class CreditConversationService {

    private static final Logger log = LoggerFactory.getLogger(CreditConversationService.class);

    static final Duration DRAFT_TTL = Duration.ofMinutes(15);
    static final String UNAVAILABLE = "⚠️ Le service de crédit est momentanément indisponible. "
            + "Aucune demande n'a été enregistrée. Réessayez dans quelques minutes.";

    private static final Pattern NUMBER = Pattern.compile("(\\d[\\d\\s.,]*)");

    enum Step { ASK_AMOUNT, ASK_DURATION, CONFIRM }

    static final class Draft {
        Step step = Step.ASK_AMOUNT;
        BigDecimal amount;
        Integer duration;
        Instant updatedAt;
    }

    private final CreditGateway gateway;
    private final Clock clock;
    private final Map<String, Draft> drafts = new ConcurrentHashMap<>();

    @Autowired
    public CreditConversationService(CreditGateway gateway) {
        this(gateway, Clock.systemDefaultZone());
    }

    CreditConversationService(CreditGateway gateway, Clock clock) {
        this.gateway = gateway;
        this.clock = clock;
    }

    /**
     * Traite le message s'il concerne le crédit.
     * @return la réponse à envoyer, ou vide si le message est pour l'assistant IA.
     */
    public Optional<String> handle(String chatId, String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        String command = text.toLowerCase(Locale.ROOT).split("\\s+")[0].replaceAll("@\\S+$", "");

        switch (command) {
            case "/lier":
                return Optional.of(link(chatId, text));
            case "/credit":
            case "/crédit":
                return Optional.of(start(chatId));
            case "/annuler":
                return Optional.of(cancel(chatId));
            case "/mes_demandes":
                return Optional.of(listRequests(chatId));
            case "/statut":
                return Optional.of(status(chatId, text));
            default:
                break;
        }

        Draft draft = activeDraft(chatId);
        if (draft == null) {
            return Optional.empty();
        }
        draft.updatedAt = clock.instant();
        return Optional.of(switch (draft.step) {
            case ASK_AMOUNT -> onAmount(draft, text);
            case ASK_DURATION -> onDuration(draft, text);
            case CONFIRM -> onConfirmation(chatId, draft, text);
        });
    }

    /** Vrai si un dépôt est en cours (utile pour les tests et le suivi). */
    public boolean hasDraft(String chatId) {
        return activeDraft(chatId) != null;
    }

    private Draft activeDraft(String chatId) {
        Draft d = drafts.get(chatId);
        if (d != null && d.updatedAt.plus(DRAFT_TTL).isBefore(clock.instant())) {
            drafts.remove(chatId);
            log.info("Brouillon de crédit expiré pour le chat {} : aucune demande créée", chatId);
            return null;
        }
        return d;
    }

    private String link(String chatId, String text) {
        String[] parts = text.split("\\s+");
        if (parts.length < 2) {
            return "Envoyez /lier suivi du code affiché dans l'application E-Bank (menu Telegram). Exemple : /lier ABC123";
        }
        try {
            return "✅ " + gateway.linkAccount(chatId, parts[1])
                    + "\nEnvoyez /credit pour déposer une demande ou /mes_demandes pour suivre vos demandes.";
        } catch (CreditToolException e) {
            return "❌ " + e.getMessage();
        } catch (CreditServiceUnavailableException e) {
            return UNAVAILABLE;
        }
    }

    private String start(String chatId) {
        // On vérifie d'abord que le compte est associé à un client E-Bank
        try {
            gateway.myRequests(chatId);
        } catch (CreditToolException e) {
            return "🔒 " + e.getMessage();
        } catch (CreditServiceUnavailableException e) {
            return UNAVAILABLE;
        }
        Draft d = new Draft();
        d.updatedAt = clock.instant();
        drafts.put(chatId, d);
        return "💳 Nouvelle demande de crédit.\nQuel montant souhaitez-vous emprunter (en MAD, minimum 1 000) ?"
                + "\n(/annuler pour abandonner)";
    }

    private String cancel(String chatId) {
        boolean hadDraft = drafts.remove(chatId) != null;
        return hadDraft
                ? "Demande abandonnée. Aucune demande n'a été enregistrée."
                : "Aucune demande en cours.";
    }

    private String onAmount(Draft d, String text) {
        BigDecimal amount = parseNumber(text);
        if (amount == null) {
            return "Je n'ai pas compris le montant. Indiquez un nombre, par exemple : 50000";
        }
        if (amount.compareTo(BigDecimal.valueOf(1000)) < 0) {
            return "Le montant minimum est de 1 000 MAD. Quel montant souhaitez-vous ?";
        }
        d.amount = amount;
        d.step = Step.ASK_DURATION;
        return "Sur combien de mois souhaitez-vous rembourser (1 à 60) ?";
    }

    private String onDuration(Draft d, String text) {
        BigDecimal value = parseNumber(text);
        if (value == null) {
            return "Je n'ai pas compris la durée. Indiquez un nombre de mois, par exemple : 24";
        }
        int months = text.toLowerCase(Locale.ROOT).matches(".*\\ban(s|nées?)?\\b.*")
                ? value.intValue() * 12
                : value.intValue();
        if (months < 1 || months > 60) {
            return "La durée doit être comprise entre 1 et 60 mois. Quelle durée souhaitez-vous ?";
        }
        d.duration = months;
        d.step = Step.CONFIRM;
        return "📝 Récapitulatif de votre demande :\n"
                + "• Montant : " + format(d.amount) + " MAD\n"
                + "• Durée : " + months + " mois\n\n"
                + "Confirmez-vous le dépôt de cette demande ? Répondez OUI pour confirmer ou NON pour annuler.";
    }

    private String onConfirmation(String chatId, Draft d, String text) {
        String answer = text.toLowerCase(Locale.ROOT).replaceAll("[!.\\s]+$", "");
        if (List.of("oui", "o", "yes", "confirmer", "je confirme", "/confirmer").contains(answer)) {
            try {
                // Seul point où une demande est créée : appel de l'outil MCP
                SubmittedRequest created = gateway.submit(chatId, d.amount, d.duration);
                drafts.remove(chatId);
                return "✅ Votre demande est enregistrée.\nRéférence : " + created.reference()
                        + "\nStatut : En attente.\nVous la retrouvez aussi dans votre espace E-Bank."
                        + "\nSuivi : /statut " + created.reference();
            } catch (CreditToolException e) {
                drafts.remove(chatId);
                return "❌ Demande refusée par le service : " + e.getMessage();
            } catch (CreditServiceUnavailableException e) {
                // On garde le brouillon : le client peut répondre OUI à nouveau plus tard
                return UNAVAILABLE + "\nVotre récapitulatif est conservé : répondez OUI pour réessayer ou NON pour annuler.";
            }
        }
        if (List.of("non", "n", "no", "annuler").contains(answer)) {
            drafts.remove(chatId);
            return "Demande abandonnée. Aucune demande n'a été enregistrée.";
        }
        return "Merci de répondre OUI pour confirmer le dépôt ou NON pour l'annuler.";
    }

    private String listRequests(String chatId) {
        try {
            List<RequestView> list = gateway.myRequests(chatId);
            if (list.isEmpty()) {
                return "Vous n'avez aucune demande de crédit. Envoyez /credit pour en déposer une.";
            }
            StringBuilder sb = new StringBuilder("📋 Vos demandes de crédit :\n");
            for (RequestView r : list) {
                sb.append("\n• ").append(r.reference())
                        .append(" : ").append(format(r.amount())).append(" MAD sur ").append(r.duration()).append(" mois")
                        .append(" | ").append(label(r.status()))
                        .append(" | ").append("TELEGRAM".equals(r.source()) ? "Telegram" : "Web");
                if (r.reason() != null && !r.reason().isBlank()) {
                    sb.append("\n   Motif : ").append(r.reason());
                }
            }
            return sb.toString();
        } catch (CreditToolException e) {
            return "🔒 " + e.getMessage();
        } catch (CreditServiceUnavailableException e) {
            return UNAVAILABLE;
        }
    }

    private String status(String chatId, String text) {
        String[] parts = text.split("\\s+");
        if (parts.length < 2) {
            return "Envoyez /statut suivi de la référence. Exemple : /statut CR-20261218-ABC123";
        }
        try {
            RequestView r = gateway.status(chatId, parts[1]);
            return "Demande " + r.reference() + "\n• Montant : " + format(r.amount()) + " MAD\n• Durée : "
                    + r.duration() + " mois\n• Statut : " + label(r.status())
                    + (r.reason() == null || r.reason().isBlank() ? "" : "\n• Motif : " + r.reason());
        } catch (CreditToolException e) {
            return "❌ " + e.getMessage();
        } catch (CreditServiceUnavailableException e) {
            return UNAVAILABLE;
        }
    }

    static BigDecimal parseNumber(String text) {
        Matcher m = NUMBER.matcher(text);
        if (!m.find()) {
            return null;
        }
        String raw = m.group(1).replaceAll("\\s", "").trim();
        // "50.000" ou "50,000" -> séparateur de milliers ; "1500,50" -> décimale
        if (raw.matches("\\d{1,3}([.,]\\d{3})+")) {
            raw = raw.replaceAll("[.,]", "");
        } else {
            raw = raw.replace(',', '.');
        }
        try {
            return new BigDecimal(raw.replaceAll("[.]$", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String format(BigDecimal amount) {
        return amount == null ? "?" : NumberFormat.getNumberInstance(Locale.FRANCE).format(amount)
                .replace('\u202F', ' ').replace('\u00A0', ' ');
    }

    private static String label(String status) {
        return switch (status == null ? "" : status) {
            case "PENDING" -> "⏳ En attente";
            case "ACCEPTED" -> "✅ Acceptée";
            case "REJECTED" -> "❌ Refusée";
            default -> status;
        };
    }
}
