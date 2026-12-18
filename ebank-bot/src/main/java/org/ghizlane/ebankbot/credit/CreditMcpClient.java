package org.ghizlane.ebankbot.credit;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client MCP (Streamable HTTP) vers le credit-service. Chaque requête HTTP
 * porte le jeton Keycloak du bot ; le serveur MCP n'accepte que le rôle TELEGRAM_BOT.
 */
@Component
public class CreditMcpClient implements CreditGateway {

    private static final Logger log = LoggerFactory.getLogger(CreditMcpClient.class);

    private final String serverUrl;
    private final KeycloakTokenProvider tokens;
    private final JsonMapper json = JsonMapper.builder().build();
    private McpSyncClient client;

    public CreditMcpClient(@Value("${ebank.credit-service.url}") String serverUrl,
                           KeycloakTokenProvider tokens) {
        this.serverUrl = serverUrl;
        this.tokens = tokens;
    }

    private synchronized McpSyncClient client() {
        if (client == null) {
            HttpClientStreamableHttpTransport transport = HttpClientStreamableHttpTransport.builder(serverUrl)
                    .endpoint("/mcp")
                    .httpRequestCustomizer((builder, method, uri, body, context) ->
                            builder.header("Authorization", "Bearer " + tokens.accessToken()))
                    .build();
            McpSyncClient c = McpClient.sync(transport)
                    .requestTimeout(Duration.ofSeconds(15))
                    .build();
            c.initialize();
            client = c;
            log.info("Client MCP connecté au credit-service ({}/mcp)", serverUrl);
        }
        return client;
    }

    private synchronized void reset() {
        if (client != null) {
            try {
                client.closeGracefully();
            } catch (Exception ignored) {
                // connexion déjà perdue
            }
            client = null;
        }
    }

    /** Appelle un outil MCP et renvoie son contenu texte (JSON). */
    private String call(String tool, Map<String, Object> args) {
        McpSchema.CallToolResult result;
        try {
            result = client().callTool(new McpSchema.CallToolRequest(tool, args));
        } catch (Exception first) {
            // La session MCP a pu expirer (redémarrage du service) : on retente une fois
            reset();
            try {
                result = client().callTool(new McpSchema.CallToolRequest(tool, args));
            } catch (Exception e) {
                reset();
                log.error("Appel MCP {} impossible : {}", tool, e.getMessage());
                throw new CreditServiceUnavailableException("credit-service injoignable", e);
            }
        }
        String text = result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(c -> ((McpSchema.TextContent) c).text())
                .findFirst()
                .orElse("");
        if (Boolean.TRUE.equals(result.isError())) {
            // Le message d'erreur peut être répété sur plusieurs lignes : on le dédoublonne
            throw new CreditToolException(text.lines().map(String::strip).filter(l -> !l.isEmpty())
                    .distinct().collect(java.util.stream.Collectors.joining("\n")));
        }
        return text;
    }

    @Override
    public String linkAccount(String chatId, String code) {
        Map<String, Object> r = json.readValue(call("linkTelegramAccount", Map.of("chatId", chatId, "code", code)),
                new TypeReference<Map<String, Object>>() { });
        return String.valueOf(r.get("message"));
    }

    @Override
    public SubmittedRequest submit(String chatId, BigDecimal amount, int duration) {
        Map<String, Object> args = new LinkedHashMap<>();
        args.put("chatId", chatId);
        args.put("amount", amount);
        args.put("duration", duration);
        return json.readValue(call("submitCreditRequest", args), SubmittedRequest.class);
    }

    @Override
    public List<RequestView> myRequests(String chatId) {
        return json.readValue(call("getMyCreditRequests", Map.of("chatId", chatId)),
                new TypeReference<List<RequestView>>() { });
    }

    @Override
    public RequestView status(String chatId, String reference) {
        return json.readValue(call("getCreditRequestStatus", Map.of("chatId", chatId, "reference", reference)),
                RequestView.class);
    }

    @PreDestroy
    public void close() {
        reset();
    }
}
