package org.ghizlane.notificationservice.services;

import org.ghizlane.notificationservice.entities.Notification;
import org.ghizlane.notificationservice.entities.NotificationType;
import org.ghizlane.notificationservice.kafka.CreditDecisionEvent;
import org.ghizlane.notificationservice.repositories.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    /**
     * Crée la notification d'une décision, une seule fois par eventId.
     * @return true si une notification a été créée, false si l'événement était déjà traité.
     */
    @Transactional
    public boolean handleDecision(CreditDecisionEvent event) {
        if (event.eventId() == null || event.customerSubject() == null || event.reference() == null) {
            log.warn("Événement ignoré (incomplet) : {}", event);
            return false;
        }
        if (repository.existsByEventId(event.eventId())) {
            log.info("Événement {} déjà traité : aucun doublon créé", event.eventId());
            return false;
        }

        boolean accepted = "ACCEPTED".equals(event.status());
        String amount = event.amount() == null ? "" :
                NumberFormat.getNumberInstance(Locale.FRANCE).format(event.amount()) + " MAD";

        Notification n = new Notification();
        n.setEventId(event.eventId());
        n.setCustomerSubject(event.customerSubject());
        n.setReference(event.reference());
        n.setType(accepted ? NotificationType.ACCEPTED : NotificationType.REJECTED);
        n.setTitle(accepted ? "Demande acceptée" : "Demande refusée");
        n.setMessage("Votre demande " + event.reference()
                + (amount.isEmpty() ? "" : " de " + amount)
                + (accepted ? " a été acceptée." : " a été refusée.")
                + (event.reason() == null || event.reason().isBlank() ? "" : " Motif : " + event.reason()));
        n.setCreatedAt(LocalDateTime.now());
        try {
            repository.saveAndFlush(n);
        } catch (DataIntegrityViolationException e) {
            // Deux livraisons simultanées du même événement : la contrainte d'unicité tranche
            log.info("Événement {} déjà traité (contrainte d'unicité)", event.eventId());
            return false;
        }
        log.info("Notification créée pour {} ({})", event.reference(), n.getType());
        return true;
    }

    @Transactional(readOnly = true)
    public List<Notification> myNotifications(String customerSubject) {
        return repository.findByCustomerSubjectOrderByCreatedAtDesc(customerSubject);
    }

    @Transactional(readOnly = true)
    public long unreadCount(String customerSubject) {
        return repository.countByCustomerSubjectAndReadFalse(customerSubject);
    }

    @Transactional
    public Notification markAsRead(Long id, String customerSubject) {
        Notification n = repository.findByIdAndCustomerSubject(id, customerSubject)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable"));
        n.setRead(true);
        return n;
    }

    @Transactional
    public void markAllAsRead(String customerSubject) {
        repository.findByCustomerSubjectOrderByCreatedAtDesc(customerSubject)
                .forEach(n -> n.setRead(true));
    }
}
