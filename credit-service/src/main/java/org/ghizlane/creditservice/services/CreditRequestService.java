
package org.ghizlane.creditservice.services;

import org.ghizlane.creditservice.dto.CreateCreditRequestDTO;
import org.ghizlane.creditservice.dto.CreditDecisionDTO;
import org.ghizlane.creditservice.dto.CreditRequestResponseDTO;
import org.ghizlane.creditservice.entities.CreditRequest;
import org.ghizlane.creditservice.enums.CreditRequestSource;
import org.ghizlane.creditservice.enums.CreditRequestStatus;
import org.ghizlane.creditservice.repositories.CreditRequestRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ghizlane.creditservice.dto.CreditDashboardDTO;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CreditRequestService {

    private final CreditRequestRepository repository;

    public CreditRequestService(CreditRequestRepository repository) {
        this.repository = repository;
    }

    // Générer une référence unique
    private String generateReference() {
        String reference;

        do {
            String date = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMdd"));

            String uniquePart = UUID.randomUUID()
                    .toString()
                    .substring(0, 6)
                    .toUpperCase();

            reference = "CR-" + date + "-" + uniquePart;

        } while (repository.existsByReference(reference));

        return reference;
    }

    // Convertir une entité en DTO
    private CreditRequestResponseDTO toDTO(CreditRequest request) {
        CreditRequestResponseDTO dto = new CreditRequestResponseDTO();

        dto.setId(request.getId());
        dto.setReference(request.getReference());
        dto.setAmount(request.getAmount());
        dto.setDuration(request.getDuration());
        dto.setStatus(request.getStatus());
        dto.setSource(request.getSource());
        dto.setReason(request.getReason());
        dto.setSubmissionDate(request.getSubmissionDate());
        dto.setDecisionDate(request.getDecisionDate());

        return dto;
    }

    // Créer une nouvelle demande de crédit
    public CreditRequestResponseDTO createRequest(
            CreateCreditRequestDTO dto,
            String customerSubject,
            CreditRequestSource source) {

        CreditRequest request = new CreditRequest();

        request.setReference(generateReference());
        request.setAmount(dto.getAmount());
        request.setDuration(dto.getDuration());
        request.setStatus(CreditRequestStatus.PENDING);
        request.setSource(source);
        request.setCustomerSubject(customerSubject);
        request.setSubmissionDate(LocalDateTime.now());

        CreditRequest savedRequest = repository.save(request);

        return toDTO(savedRequest);
    }

    // Récupérer les demandes d'un client
    @Transactional(readOnly = true)
    public List<CreditRequestResponseDTO> getMyRequests(
            String customerSubject) {

        return repository
                .findByCustomerSubjectOrderBySubmissionDateDesc(customerSubject)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // Accepter ou refuser une demande
    public CreditRequestResponseDTO makeDecision(
            String reference,
            CreditDecisionDTO dto) {

        CreditRequest request = repository
                .findByReference(reference)
                .orElseThrow(() -> new RuntimeException(
                        "Demande introuvable : " + reference
                ));

        if (request.getStatus() != CreditRequestStatus.PENDING) {
            throw new IllegalStateException(
                    "Cette demande a déjà été traitée."
            );
        }

        if (dto.getStatus() != CreditRequestStatus.ACCEPTED
                && dto.getStatus() != CreditRequestStatus.REJECTED) {
            throw new IllegalArgumentException(
                    "La décision doit être ACCEPTED ou REJECTED."
            );
        }

        request.setStatus(dto.getStatus());
        request.setReason(dto.getReason());
        request.setDecisionDate(LocalDateTime.now());

        CreditRequest updatedRequest = repository.save(request);

        return toDTO(updatedRequest);
    }

    // Récupérer toutes les demandes pour le conseiller
    @Transactional(readOnly = true)
    public List<CreditRequestResponseDTO> getAllRequests() {

        return repository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // Récupérer les demandes déposées pendant une période
    @Transactional(readOnly = true)
    public List<CreditRequestResponseDTO> getRequestsByPeriod(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        return repository
                .findBySubmissionDateBetween(startDate, endDate)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // Calculer les statistiques du tableau de bord
    @Transactional(readOnly = true)
    public CreditDashboardDTO getDashboard(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        List<CreditRequest> requests =
                repository.findBySubmissionDateBetween(startDate, endDate);

        long pendingCount = requests.stream()
                .filter(r -> r.getStatus() == CreditRequestStatus.PENDING)
                .count();

        long acceptedCount = requests.stream()
                .filter(r -> r.getStatus() == CreditRequestStatus.ACCEPTED)
                .count();

        long rejectedCount = requests.stream()
                .filter(r -> r.getStatus() == CreditRequestStatus.REJECTED)
                .count();

        double averageDelay = requests.stream()
                .filter(r -> r.getDecisionDate() != null)
                .mapToLong(r ->
                        java.time.Duration.between(
                                r.getSubmissionDate(),
                                r.getDecisionDate()
                        ).toDays()
                )
                .average()
                .orElse(0.0);

        return new CreditDashboardDTO(
                pendingCount,
                acceptedCount,
                rejectedCount,
                Math.round(averageDelay * 100.0) / 100.0
        );
    }

}
