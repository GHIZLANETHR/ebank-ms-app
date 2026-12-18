package org.ghizlane.creditservice.telegram;

import java.time.LocalDateTime;

public record TelegramLinkStatusDTO(
        boolean linked,
        LocalDateTime linkedAt,
        String code,
        LocalDateTime codeExpiresAt,
        String botUsername
) {
}
