package org.ghizlane.notificationservice.repositories;

import org.ghizlane.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventId(String eventId);

    List<Notification> findByCustomerSubjectOrderByCreatedAtDesc(String customerSubject);

    Optional<Notification> findByIdAndCustomerSubject(Long id, String customerSubject);

    long countByCustomerSubjectAndReadFalse(String customerSubject);

    long countByReference(String reference);
}
