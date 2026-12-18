package org.ghizlane.notificationservice;

import org.ghizlane.notificationservice.kafka.CreditDecisionEvent;
import org.ghizlane.notificationservice.services.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationApiTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    NotificationService service;

    @Test
    void clientSeesOnlyHisNotifications() throws Exception {
        service.handleDecision(new CreditDecisionEvent(UUID.randomUUID().toString(), "CREDIT_REQUEST_DECIDED",
                "CR-API-1", "owner-sub", "client1", new BigDecimal("10000"), 12, "REJECTED", "Revenus insuffisants"));

        mvc.perform(get("/notifications/me").with(jwt().jwt(j -> j.subject("owner-sub"))
                        .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reference").value("CR-API-1"))
                .andExpect(jsonPath("$[0].title").value("Demande refusée"));

        mvc.perform(get("/notifications/me").with(jwt().jwt(j -> j.subject("other-sub"))
                        .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/notifications/me").with(jwt().jwt(j -> j.subject("advisor"))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADVISOR"))))
                .andExpect(status().isForbidden());

        mvc.perform(get("/notifications/me")).andExpect(status().isUnauthorized());
    }
}
