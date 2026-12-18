package org.ghizlane.ebankbot.credit;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CreditConversationServiceTests {

    /** Faux credit-service : enregistre les dépôts reçus. */
    static class FakeGateway implements CreditGateway {
        final List<String> submitted = new ArrayList<>();
        boolean linked = true;
        boolean down = false;

        private void check() {
            if (down) throw new CreditServiceUnavailableException("down", null);
            if (!linked) throw new CreditToolException("Ce compte Telegram n'est pas associé à un client E-Bank.");
        }

        public String linkAccount(String chatId, String code) {
            if (down) throw new CreditServiceUnavailableException("down", null);
            linked = true;
            return "Compte Telegram associé au client client1.";
        }

        public SubmittedRequest submit(String chatId, BigDecimal amount, int duration) {
            check();
            submitted.add(amount + "/" + duration);
            return new SubmittedRequest("CR-20261218-AAA111", "PENDING", amount, duration, "ok");
        }

        public List<RequestView> myRequests(String chatId) {
            check();
            return submitted.isEmpty() ? List.of() : List.of(new RequestView("CR-20261218-AAA111",
                    new BigDecimal("30000"), 24, "PENDING", "TELEGRAM", null, null, null));
        }

        public RequestView status(String chatId, String reference) {
            check();
            return new RequestView(reference, new BigDecimal("30000"), 24, "ACCEPTED", "TELEGRAM", "OK", null, null);
        }
    }

    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-18T10:00:00Z");
        public ZoneId getZone() { return ZoneId.of("UTC"); }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }

    final FakeGateway gateway = new FakeGateway();
    final MutableClock clock = new MutableClock();
    final CreditConversationService bot = new CreditConversationService(gateway, clock);

    private String say(String text) {
        return bot.handle("42", text).orElse(null);
    }

    @Test
    void depotAvecRecapitulatifPuisConfirmationExplicite() {
        assertThat(say("/credit")).contains("Quel montant");
        assertThat(say("30 000 MAD")).contains("combien de mois");
        String recap = say("2 ans");
        assertThat(recap).contains("Récapitulatif").contains("30 000").contains("24 mois").contains("OUI");
        assertThat(gateway.submitted).isEmpty();

        assertThat(say("peut-être")).contains("OUI pour confirmer");
        assertThat(gateway.submitted).isEmpty();

        assertThat(say("Oui")).contains("CR-20261218-AAA111");
        assertThat(gateway.submitted).containsExactly("30000/24");
        assertThat(bot.hasDraft("42")).isFalse();
    }

    @Test
    void echangeInterrompuNeCreeAucuneDemande() {
        say("/credit");
        say("50000");
        say("12");
        assertThat(say("non")).contains("Aucune demande");
        say("/credit");
        say("50000");
        assertThat(say("/annuler")).contains("Aucune demande");
        assertThat(gateway.submitted).isEmpty();
    }

    @Test
    void brouillonAbandonneExpire() {
        say("/credit");
        say("50000");
        say("12");
        clock.now = clock.now.plus(CreditConversationService.DRAFT_TTL).plusSeconds(1);
        // "oui" n'est plus rattaché à un dépôt : il part vers l'assistant IA
        assertThat(bot.handle("42", "oui")).isEmpty();
        assertThat(gateway.submitted).isEmpty();
    }

    @Test
    void valideMontantEtDuree() {
        say("/credit");
        assertThat(say("500")).contains("minimum");
        assertThat(say("abc")).contains("pas compris");
        say("20000");
        assertThat(say("90")).contains("entre 1 et 60");
    }

    @Test
    void compteNonAssocie() {
        gateway.linked = false;
        assertThat(say("/credit")).contains("pas associé");
        assertThat(bot.hasDraft("42")).isFalse();
        assertThat(say("/lier ABC123")).contains("client1");
        assertThat(say("/credit")).contains("Quel montant");
    }

    @Test
    void serviceIndisponibleMessageClairEtRecapConserve() {
        say("/credit");
        say("20000");
        say("10");
        gateway.down = true;
        assertThat(say("oui")).contains("indisponible").contains("Aucune demande");
        assertThat(bot.hasDraft("42")).isTrue();
        gateway.down = false;
        assertThat(say("oui")).contains("CR-20261218-AAA111");
    }

    @Test
    void suiviDesDemandes() {
        assertThat(say("/mes_demandes")).contains("aucune demande");
        gateway.submitted.add("x");
        assertThat(say("/mes_demandes")).contains("CR-20261218-AAA111").contains("En attente");
        assertThat(say("/statut CR-20261218-AAA111")).contains("Acceptée").contains("Motif");
    }

    @Test
    void lesAutresMessagesVontALAssistantIA() {
        assertThat(bot.handle("42", "Affiche tous les clients")).isEmpty();
    }

    @Test
    void parseNumber() {
        assertThat(CreditConversationService.parseNumber("50 000 MAD")).isEqualByComparingTo("50000");
        assertThat(CreditConversationService.parseNumber("50.000")).isEqualByComparingTo("50000");
        assertThat(CreditConversationService.parseNumber("1500,50")).isEqualByComparingTo("1500.50");
        assertThat(CreditConversationService.parseNumber("aucun")).isNull();
    }
}
