package org.ghizlane.creditservice.telegram;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * Association du compte Telegram depuis une session Angular authentifiée.
 */
@RestController
@RequestMapping("/telegram-link")
public class TelegramLinkController {

    private final TelegramLinkService service;

    public TelegramLinkController(TelegramLinkService service) {
        this.service = service;
    }

    @GetMapping
    public TelegramLinkStatusDTO status(@AuthenticationPrincipal Jwt jwt) {
        return service.status(jwt.getSubject());
    }

    @PostMapping("/code")
    public TelegramLinkStatusDTO generateCode(@AuthenticationPrincipal Jwt jwt) {
        return service.generateCode(jwt.getSubject(), jwt.getClaimAsString("preferred_username"));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt) {
        service.unlink(jwt.getSubject());
    }
}
