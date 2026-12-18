package org.ghizlane.creditservice.repositories;

import org.ghizlane.creditservice.entities.CreditRequest;
import org.ghizlane.creditservice.enums.CreditRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository
        extends JpaRepository<CreditRequest, Long> {

    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findByCustomerSubjectOrderBySubmissionDateDesc(
            String customerSubject
    );

    List<CreditRequest> findAllByOrderBySubmissionDateDesc();

    List<CreditRequest> findByStatus(CreditRequestStatus status);

    List<CreditRequest> findBySubmissionDateBetweenOrderBySubmissionDateDesc(
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    boolean existsByReference(String reference);
}
