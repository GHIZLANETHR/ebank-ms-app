
package org.ghizlane.ebankbot.Controllers;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
public class ChatbotController {

    private final ChatClient chatClient;

    public ChatbotController(
            ChatClient.Builder builder,
            ToolCallbackProvider toolCallbackProvider) {

        this.chatClient = builder
                .defaultTools(toolCallbackProvider)
                .defaultSystem("""
                        Tu es un assistant intelligent pour une application
                        bancaire de démonstration.

                        Tu as accès aux outils MCP de Customer-Service
                        et EBank-Service.

                        Règles :
                        - Utilise les outils MCP pour récupérer les données
                          des clients et des comptes bancaires.
                        - Pour afficher tous les comptes, utilise getAllAccounts.
                        - Pour rechercher un compte, utilise getAccountById.
                        - Pour rechercher les comptes d'un client,
                          utilise getAccountsByCustomerId.
                        - Ne prétends jamais avoir récupéré des données
                          sans avoir appelé l'outil correspondant.
                        - Réponds en français.
                        - Présente les résultats de manière claire.
                        - Les données de cette application de démonstration
                          sont fictives.
                        """)
                .build();
    }

    @GetMapping
    public String chat(
            @RequestParam(defaultValue = "Bonjour") String query) {

        return chatClient.prompt()
                .user(query)
                .call()
                .content();
    }
}
