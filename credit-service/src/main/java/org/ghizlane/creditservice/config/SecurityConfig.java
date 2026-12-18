package org.ghizlane.creditservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

/**
 * Sécurité OAuth2 / JWT (Keycloak). Les droits sont appliqués côté serveur :
 * - CLIENT  : dépôt et consultation de ses propres demandes ;
 * - ADVISOR : consultation de toutes les demandes, décision, tableau de bord.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        // Les rôles Keycloak (realm_access.roles) deviennent des ROLE_xxx
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>(scopes.convert(jwt));
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
                for (Object role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            return authorities;
        });
        return converter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()

                        // Client
                        .requestMatchers(HttpMethod.POST, "/credit-requests").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/credit-requests/me").hasRole("CLIENT")

                        // Conseiller
                        .requestMatchers(HttpMethod.GET,
                                "/credit-requests",
                                "/credit-requests/period",
                                "/credit-requests/dashboard").hasRole("ADVISOR")
                        .requestMatchers(HttpMethod.PATCH, "/credit-requests/*/decision").hasRole("ADVISOR")

                        // Détail d'une demande : contrôle du propriétaire dans le service
                        .requestMatchers(HttpMethod.GET, "/credit-requests/*").hasAnyRole("CLIENT", "ADVISOR")

                        // Association Telegram depuis Angular (client connecté)
                        .requestMatchers("/telegram-link", "/telegram-link/**").hasRole("CLIENT")

                        // Endpoint MCP : réservé au chatbot (jeton client_credentials)
                        .requestMatchers("/mcp", "/mcp/**").hasRole("TELEGRAM_BOT")

                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }
}
