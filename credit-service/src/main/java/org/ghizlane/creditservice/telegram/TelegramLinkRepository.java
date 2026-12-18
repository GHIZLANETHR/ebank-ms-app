package org.ghizlane.creditservice.telegram;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {

    Optional<TelegramLink> findByCustomerSubject(String customerSubject);

    Optional<TelegramLink> findByLinkCode(String linkCode);

    Optional<TelegramLink> findByChatId(String chatId);
}
