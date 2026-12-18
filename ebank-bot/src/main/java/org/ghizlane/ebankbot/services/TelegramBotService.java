
package org.ghizlane.ebankbot.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PreDestroy;
import org.ghizlane.ebankbot.credit.CreditConversationService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class TelegramBotService {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.bot.enabled:true}")
    private boolean enabled;

    // Modifiable pour les tests (faux serveur Telegram)
    @Value("${telegram.bot.api-base-url:https://api.telegram.org}")
    private String apiBaseUrl;

    private final CreditConversationService creditConversation;

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile Thread pollingThread;
    private long offset = 0;

    public TelegramBotService(
            ChatClient.Builder chatClientBuilder,
            ToolCallbackProvider toolCallbackProvider,
            ObjectMapper objectMapper,
            CreditConversationService creditConversation) {

        this.creditConversation = creditConversation;

        this.chatClient = chatClientBuilder
                .defaultTools(toolCallbackProvider)
                .defaultSystem("""
                        Tu es EBank AI Assistant, un assistant bancaire intelligent.

                        Tu as accès aux outils MCP de Customer-Service
                        et EBank-Service.

                        Règles :
                        - Utilise les outils MCP pour consulter les clients
                          et les comptes bancaires.
                        - Utilise getAllCustomers pour afficher les clients.
                        - Utilise getCustomerById pour rechercher un client.
                        - Utilise getAllAccounts pour afficher les comptes.
                        - Utilise getAccountById pour rechercher un compte.
                        - Utilise getAccountsByCustomerId pour consulter
                          les comptes d'un client.
                        - Ne jamais inventer des données bancaires.
                        - Réponds toujours en français.
                        - Les données sont fictives.
                        """)
                .build();

        this.objectMapper = objectMapper;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startBot() {

        if (!enabled) {
            return;
        }

        if (running.compareAndSet(false, true)) {
            pollingThread = Thread.ofVirtual()
                    .name("telegram-polling")
                    .start(this::pollUpdates);

            System.out.println("Telegram Bot démarré !");
        }
    }

    private void pollUpdates() {

        while (running.get()) {
            try {
                String url = apiBaseUrl + "/bot"
                        + botToken
                        + "/getUpdates?offset="
                        + offset
                        + "&timeout=30&allowed_updates=%5B%22message%22%5D";

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(40))
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                JsonNode root = objectMapper.readTree(response.body());

                if (!root.path("ok").asBoolean()) {
                    throw new IllegalStateException(
                            "Erreur lors de la récupération des messages Telegram"
                    );
                }

                for (JsonNode update : root.path("result")) {

                    offset = update.path("update_id").asLong() + 1;

                    JsonNode message = update.path("message");

                    if (message.isMissingNode()
                            || message.path("text").isMissingNode()
                            || message.path("from").path("is_bot").asBoolean()) {
                        continue;
                    }

                    String chatId = message.path("chat")
                            .path("id").asText();

                    String userMessage = message.path("text").asText();

                    processMessage(chatId, userMessage);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;

            } catch (Exception e) {
                if (running.get()) {
                    System.err.println(
                            "Erreur Telegram : " + e.getMessage()
                    );

                    try {
                        Thread.sleep(5000);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
    }

    private void processMessage(String chatId, String userMessage) throws Exception {

        try {
            String answer;

            // Parcours crédit (dépôt avec confirmation, association, suivi) via MCP
            Optional<String> creditAnswer = creditConversation.handle(chatId, userMessage);

            if (creditAnswer.isPresent()) {

                answer = creditAnswer.get();

            } else if (userMessage.equals("/start")) {

                answer = """
                        Bonjour ! Bienvenue dans EBank AI Assistant.

                        Crédit :
                        /lier CODE - associer ce compte Telegram à votre espace E-Bank
                        /credit - déposer une demande de crédit
                        /mes_demandes - suivre vos demandes
                        /statut REFERENCE - statut d'une demande
                        /annuler - abandonner le dépôt en cours

                        Vous pouvez aussi poser vos questions en français
                        sur les clients et les comptes bancaires.
                        /help - aide
                        """;

            } else if (userMessage.equals("/help")) {

                answer = """
                        Aide - EBank AI Assistant

                        Fonctionnalités disponibles :

                        1. Consultation des clients.
                        2. Recherche d'un client par ID.
                        3. Consultation des comptes bancaires.
                        4. Recherche d'un compte par ID.
                        5. Consultation des comptes d'un client.
                        6. Demande de crédit : /lier CODE puis /credit
                        7. Suivi des demandes : /mes_demandes, /statut REFERENCE

                        Vous pouvez écrire vos questions en français.
                        """;

            } else {

                answer = chatClient.prompt()
                        .user(userMessage)
                        .call()
                        .content();

                if (answer == null || answer.isBlank()) {
                    answer = "Désolé, je n'ai pas pu générer une réponse.";
                }
            }

            sendMessage(chatId, answer);

        } catch (Exception e) {

            System.err.println(
                    "Erreur traitement message : " + e.getMessage()
            );

            sendMessage(
                    chatId,
                    "Désolé, une erreur est survenue. Réessayez plus tard."
            );
        }
    }

    private void sendMessage(String chatId, String text) throws Exception {

        ObjectNode body = objectMapper.createObjectNode();

        body.put("chat_id", chatId);

        body.put(
                "text",
                text.length() > 4000
                        ? text.substring(0, 4000)
                        : text
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        apiBaseUrl + "/bot"
                                + botToken
                                + "/sendMessage"
                ))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(body)
                ))
                .build();

        httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    @PreDestroy
    public void stopBot() {

        running.set(false);

        if (pollingThread != null) {
            pollingThread.interrupt();
        }
    }
}
