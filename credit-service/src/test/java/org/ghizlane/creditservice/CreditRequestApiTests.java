package org.ghizlane.creditservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vérifie les règles d'accès côté serveur et le cycle de vie d'une demande.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CreditRequestApiTests {

    @Autowired
    MockMvc mvc;

    static JwtRequestPostProcessor client(String sub) {
        return jwt().jwt(j -> j.subject(sub).claim("preferred_username", sub))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    static JwtRequestPostProcessor advisor() {
        return jwt().jwt(j -> j.subject("advisor-1").claim("preferred_username", "advisor1"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADVISOR"));
    }

    private String createRequest(String sub) throws Exception {
        String body = mvc.perform(post("/credit-requests").with(client(sub))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 50000, \"duration\": 24}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.source").value("ANGULAR"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.reference");
    }

    @Test
    void clientCreatesRequestAndSeesItInHisSpace() throws Exception {
        String ref = createRequest("client-a");

        mvc.perform(get("/credit-requests/me").with(client("client-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.reference == '" + ref + "')]").exists());

        mvc.perform(get("/credit-requests/" + ref).with(client("client-a")))
                .andExpect(status().isOk());
    }

    @Test
    void anotherClientCannotReadTheRequest() throws Exception {
        String ref = createRequest("client-a");

        mvc.perform(get("/credit-requests/" + ref).with(client("client-b")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/credit-requests/me").with(client("client-b")))
                .andExpect(jsonPath("$[?(@.reference == '" + ref + "')]").doesNotExist());
    }

    @Test
    void clientCannotAccessDashboardNorDecide() throws Exception {
        String ref = createRequest("client-a");

        mvc.perform(get("/credit-requests/dashboard").with(client("client-a")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/credit-requests").with(client("client-a")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/credit-requests/" + ref + "/decision").with(client("client-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\",\"reason\":\"ok\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/credit-requests/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void advisorDecidesOnceAndDashboardIsUpdated() throws Exception {
        String ref = createRequest("client-a");

        mvc.perform(patch("/credit-requests/" + ref + "/decision").with(advisor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"reason\":\"Revenus insuffisants\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionDate").exists());

        // Une demande traitée conserve sa décision
        mvc.perform(patch("/credit-requests/" + ref + "/decision").with(advisor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\",\"reason\":\"Changement\"}"))
                .andExpect(status().isConflict());

        mvc.perform(get("/credit-requests/dashboard").with(advisor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rejectedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void invalidAmountOrMissingReasonGives400() throws Exception {
        mvc.perform(post("/credit-requests").with(client("client-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 10, \"duration\": 24}"))
                .andExpect(status().isBadRequest());

        String ref = createRequest("client-a");
        mvc.perform(patch("/credit-requests/" + ref + "/decision").with(advisor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\",\"reason\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownReferenceGives404() throws Exception {
        mvc.perform(get("/credit-requests/CR-INCONNUE").with(advisor()))
                .andExpect(status().isNotFound());
    }
}
