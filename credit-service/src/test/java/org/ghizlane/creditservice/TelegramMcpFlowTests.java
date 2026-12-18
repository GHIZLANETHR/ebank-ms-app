package org.ghizlane.creditservice;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.ghizlane.creditservice.repositories.CreditRequestRepository;
import org.ghizlane.creditservice.telegram.TelegramLinkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Parcours Telegram complet côté microservice, via un vrai client MCP :
 * association du compte, dépôt, suivi (extension) et contrôle d'accès.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TelegramMcpFlowTests {

    @LocalServerPort
    int port;

    @Autowired
    TelegramLinkService linkService;

    @Autowired
    CreditRequestRepository repository;

    /** Décodeur de test : le jeton "bot" porte le rôle TELEGRAM_BOT, "client" le rôle CLIENT. */
    @TestConfiguration
    static class FakeJwt {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                String role = switch (token) {
                    case "bot" -> "TELEGRAM_BOT";
                    case "client" -> "CLIENT";
                    default -> throw new BadJwtException("jeton invalide");
                };
                return Jwt.withTokenValue(token).header("alg", "none")
                        .subject(token + "-sub")
                        .claim("realm_access", Map.of("roles", List.of(role)))
                        .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
                        .build();
            };
        }
    }

    private McpSyncClient client(String token) {
        var transport = HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
                .endpoint("/mcp")
                .httpRequestCustomizer((builder, method, uri, body, ctx) ->
                        builder.header("Authorization", "Bearer " + token))
                .build();
        McpSyncClient c = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(10)).build();
        c.initialize();
        return c;
    }

    private McpSchema.CallToolResult call(McpSyncClient c, String tool, Map<String, Object> args) {
        return c.callTool(new McpSchema.CallToolRequest(tool, args));
    }

    private String text(McpSchema.CallToolResult r) {
        return ((McpSchema.TextContent) r.content().get(0)).text();
    }

    @Test
    void fullTelegramFlowThroughMcp() {
        try (McpSyncClient bot = client("bot")) {
            List<String> tools = bot.listTools().tools().stream().map(McpSchema.Tool::name).toList();
            assertThat(tools).contains("linkTelegramAccount", "submitCreditRequest",
                    "getMyCreditRequests", "getCreditRequestStatus");

            // Non associé : aucun dépôt possible
            var refused = call(bot, "submitCreditRequest",
                    Map.of("chatId", "777", "amount", 15000, "duration", 12));
            assertThat(refused.isError()).isTrue();

            // Code généré depuis la session Angular du client, saisi dans Telegram
            String code = linkService.generateCode("client-sub-42", "client1").code();
            var linked = call(bot, "linkTelegramAccount", Map.of("chatId", "777", "code", code));
            assertThat(linked.isError()).isFalse();
            assertThat(text(linked)).contains("client1");

            // Le code est à usage unique
            assertThat(call(bot, "linkTelegramAccount", Map.of("chatId", "888", "code", code)).isError()).isTrue();

            // Validation identique au canal Angular
            assertThat(call(bot, "submitCreditRequest",
                    Map.of("chatId", "777", "amount", 10, "duration", 12)).isError()).isTrue();

            var submitted = call(bot, "submitCreditRequest",
                    Map.of("chatId", "777", "amount", 15000, "duration", 12));
            assertThat(submitted.isError()).isFalse();
            assertThat(text(submitted)).contains("CR-");

            // Rattachée à l'identité vérifiée, source TELEGRAM
            var saved = repository.findByCustomerSubjectOrderBySubmissionDateDesc("client-sub-42");
            assertThat(saved).hasSize(1);
            assertThat(saved.get(0).getSource().name()).isEqualTo("TELEGRAM");

            // Extension : suivi des demandes depuis le chatbot
            var mine = call(bot, "getMyCreditRequests", Map.of("chatId", "777"));
            assertThat(text(mine)).contains(saved.get(0).getReference()).contains("PENDING");
        }
    }

    @Test
    void mcpEndpointIsReservedToTheBot() {
        assertThatThrownBy(() -> client("client")).isInstanceOf(Exception.class);
        assertThatThrownBy(() -> client("nobody")).isInstanceOf(Exception.class);
    }
}
