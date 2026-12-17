
package org.ghizlane.ebankbot.discord;

import jakarta.annotation.PreDestroy;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class DiscordBotService {

    @Value("${discord.bot.token}")
    private String botToken;

    @Value("${discord.bot.enabled:true}")
    private boolean enabled;

    private final ChatClient chatClient;

    private final AtomicBoolean running = new AtomicBoolean(false);

    private JDA jda;

    public DiscordBotService(
            ChatClient.Builder chatClientBuilder,
            ToolCallbackProvider toolCallbackProvider) {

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
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startBot() {

        if (!enabled) {
            System.out.println("Discord Bot désactivé.");
            return;
        }

        if (!running.compareAndSet(false, true)) {
            return;
        }

        try {
            jda = JDABuilder.createDefault(
                            botToken,
                            GatewayIntent.GUILD_MESSAGES,
                            GatewayIntent.DIRECT_MESSAGES,
                            GatewayIntent.MESSAGE_CONTENT
                    )
                    .addEventListeners(new DiscordMessageListener())
                    .build();

            System.out.println("Discord Bot démarré !");

        } catch (Exception e) {
            running.set(false);
            System.err.println(
                    "Erreur démarrage Discord : " + e.getMessage()
            );
        }
    }

    private class DiscordMessageListener extends ListenerAdapter {

        @Override
        public void onMessageReceived(MessageReceivedEvent event) {

            // Ignorer les messages des bots
            if (event.getAuthor().isBot()) {
                return;
            }

            String userMessage = event.getMessage().getContentRaw();

            if (userMessage == null || userMessage.isBlank()) {
                return;
            }

            MessageChannel channel = event.getChannel();

            // Traiter chaque message dans un thread virtuel
            Thread.ofVirtual().start(() ->
                    processMessage(channel, userMessage)
            );
        }
    }

    private void processMessage(
            MessageChannel channel,
            String userMessage) {

        try {
            String answer;

            if (userMessage.equalsIgnoreCase("/start")) {

                answer = """
                        Bonjour ! Bienvenue dans EBank AI Assistant.

                        Je suis votre assistant bancaire intelligent.

                        Tapez /help pour découvrir mes fonctionnalités.
                        """;

            } else if (userMessage.equalsIgnoreCase("/help")) {

                answer = """
                        Aide - EBank AI Assistant

                        Fonctionnalités disponibles :

                        1. Consultation des clients.
                        2. Recherche d'un client par ID.
                        3. Consultation des comptes bancaires.
                        4. Recherche d'un compte par ID.
                        5. Consultation des comptes d'un client.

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

            sendMessage(channel, answer);

        } catch (Exception e) {

            System.err.println(
                    "Erreur traitement message Discord : "
                            + e.getMessage()
            );

            sendMessage(
                    channel,
                    "Désolé, une erreur est survenue. Réessayez plus tard."
            );
        }
    }

    private void sendMessage(MessageChannel channel, String answer) {

        try {
            // Discord limite un message à 2000 caractères.
            int maxLength = 1900;

            for (int i = 0; i < answer.length(); i += maxLength) {

                String part = answer.substring(
                        i,
                        Math.min(i + maxLength, answer.length())
                );

                channel.sendMessage(part).queue(
                        success -> {},
                        error -> System.err.println(
                                "Erreur envoi Discord : "
                                        + error.getMessage()
                        )
                );
            }

        } catch (Exception e) {
            System.err.println(
                    "Erreur envoi message : " + e.getMessage()
            );
        }
    }

    @PreDestroy
    public void stopBot() {

        running.set(false);

        if (jda != null) {
            jda.shutdown();
            System.out.println("Discord Bot arrêté.");
        }
    }
}
