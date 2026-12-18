package org.ghizlane.creditservice.telegram;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Association entre un compte Telegram (chatId) et l'identité E-Bank
 * (sujet Keycloak). Le code est généré depuis une session Angular
 * authentifiée, puis saisi dans le chatbot : c'est ce qui prouve
 * que le compte Telegram appartient bien au client.
 */
@Entity
@Table(name = "telegram_links")
public class TelegramLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String customerSubject;

    private String customerUsername;

    @Column(unique = true)
    private String chatId;

    @Column(unique = true)
    private String linkCode;

    private LocalDateTime codeExpiresAt;

    private LocalDateTime linkedAt;

    public Long getId() { return id; }
    public String getCustomerSubject() { return customerSubject; }
    public void setCustomerSubject(String customerSubject) { this.customerSubject = customerSubject; }
    public String getCustomerUsername() { return customerUsername; }
    public void setCustomerUsername(String customerUsername) { this.customerUsername = customerUsername; }
    public String getChatId() { return chatId; }
    public void setChatId(String chatId) { this.chatId = chatId; }
    public String getLinkCode() { return linkCode; }
    public void setLinkCode(String linkCode) { this.linkCode = linkCode; }
    public LocalDateTime getCodeExpiresAt() { return codeExpiresAt; }
    public void setCodeExpiresAt(LocalDateTime codeExpiresAt) { this.codeExpiresAt = codeExpiresAt; }
    public LocalDateTime getLinkedAt() { return linkedAt; }
    public void setLinkedAt(LocalDateTime linkedAt) { this.linkedAt = linkedAt; }
}
