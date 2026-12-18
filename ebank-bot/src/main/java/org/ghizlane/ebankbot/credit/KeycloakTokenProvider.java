package org.ghizlane.ebankbot.credit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

/**
 * Jeton OAuth2 du bot (grant client_credentials auprès de Keycloak).
 * Le secret vient d'une variable d'environnement, jamais du code.
 */
@Component
public class KeycloakTokenProvider {

    private final RestClient restClient = RestClient.create();
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;

    private String token;
    private Instant expiresAt = Instant.EPOCH;

    public KeycloakTokenProvider(
            @Value("${ebank.keycloak.token-url}") String tokenUrl,
            @Value("${ebank.keycloak.client-id}") String clientId,
            @Value("${ebank.keycloak.client-secret:}") String clientSecret) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String accessToken() {
        if (token == null || Instant.now().isAfter(expiresAt.minusSeconds(30))) {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri(tokenUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);

            token = (String) response.get("access_token");
            Number expiresIn = (Number) response.getOrDefault("expires_in", 60);
            expiresAt = Instant.now().plusSeconds(expiresIn.longValue());
        }
        return token;
    }
}
