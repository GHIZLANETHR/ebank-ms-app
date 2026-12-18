package org.ghizlane.creditservice.services;

import org.ghizlane.creditservice.dto.CreateCreditRequestDTO;
import org.ghizlane.creditservice.dto.CreditDashboardDTO;
import org.ghizlane.creditservice.dto.CreditDecisionDTO;
import org.ghizlane.creditservice.dto.CreditRequestResponseDTO;
import org.ghizlane.creditservice.entities.CreditRequest;
import org.ghizlane.creditservice.enums.CreditRequestSource;
import org.ghizlane.creditservice.enums.CreditRequestStatus;
import org.ghizlane.creditservice.events.CreditEvent;
import org.ghizlane.creditservice.events.CreditEventType;
import org.ghizlane.creditservice.exceptions.CreditRequestNotFoundException;
import org.ghizlane.creditservice.exceptions.ForbiddenRequestAccessException;
import org.ghizlane.creditservice.repositories.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CreditRequestService {

    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher events;

    public CreditRequestService(CreditRequestRepository repository,
                                ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    // L'événement est remis à Kafka après le commit (voir CreditEventPublisher)
    private void raise(CreditEventType type, CreditRequest r) {
        events.publishEvent(new CreditEvent(
                UUID.randomUUID().toString(),
                type,
                LocalDateTime.now(),
                r.getReference(),
                r.getCustomerSubject(),
                r.getCustomerUsername(),
                r.getAmount(),
                r.getDuration(),
                r.getSource().name(),
                r.getStatus().name(),
                r.getReason(),
                r.getSubmissionDate(),
                r.getDecisionDate()
        ));
    }

    // Générer une référence unique : CR-AAAAMMJJ-XXXXXX
    private String generateReference() {
        String reference;
        do {
            String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            String uniquePart = UUID.randomUUID().toString()
                    .replace("-", "")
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
        dto.setCustomerUsername(request.getCustomerUsername());
        dto.setSubmissionDate(request.getSubmissionDate());
        dto.setDecisionDate(request.getDecisionDate());
        return dto;
    }

    /**
     * Créer une demande. Point d'entrée unique pour les deux canaux
     * (Angular et Telegram/MCP) : mêmes règles, même identité vérifiée.
     */
    public CreditRequestResponseDTO createRequest(
            CreateCreditRequestDTO dto,
            String customerSubject,
            String customerUsername,
            CreditRequestSource source) {

        if (customerSubject == null || customerSubject.isBlank()) {
            throw new IllegalArgumentException("Identité du client manquante.");
        }

        CreditRequest request = new CreditRequest();
        request.setReference(generateReference());
        request.setAmount(dto.getAmount());
        request.setDuration(dto.getDuration());
        request.setStatus(CreditRequestStatus.PENDING);
        request.setSource(source);
        request.setCustomerSubject(customerSubject);
        request.setCustomerUsername(customerUsername);
        request.setSubmissionDate(LocalDateTime.now());

        CreditRequest saved = repository.save(request);
        raise(CreditEventType.CREDIT_REQUEST_SUBMITTED, saved);
        return toDTO(saved);
    }

    // Demandes d'un client (triées de la plus récente à la plus ancienne)
    @Transactional(readOnly = true)
    public List<CreditRequestResponseDTO> getMyRequests(String customerSubject) {
        return repository
                .findByCustomerSubjectOrderBySubmissionDateDesc(customerSubject)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Consulter une demande par référence.
     * Un client ne peut voir que ses propres demandes ; un conseiller voit tout.
     */
    @Transactional(readOnly = true)
    public CreditRequestResponseDTO getByReference(
            String reference, String callerSubject, boolean advisor) {

        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new CreditRequestNotFoundException(reference));

        if (!advisor && !request.getCustomerSubject().equals(callerSubject)) {
            throw new ForbiddenRequestAccessException();
        }
        return toDTO(request);
    }

    // Accepter ou refuser une demande ; une demande traitée conserve sa décision
    public CreditRequestResponseDTO makeDecision(String reference, CreditDecisionDTO dto) {

        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new CreditRequestNotFoundException(reference));

        if (request.getStatus() != CreditRequestStatus.PENDING) {
            throw new IllegalStateException("Cette demande a déjà été traitée.");
        }

        if (dto.getStatus() != CreditRequestStatus.ACCEPTED
                && dto.getStatus() != CreditRequestStatus.REJECTED) {
            throw new IllegalArgumentException("La décision doit être ACCEPTED ou REJECTED.");
        }

        request.setStatus(dto.getStatus());
        request.setReason(dto.getReason().trim());
        request.setDecisionDate(LocalDateTime.now());

        CreditRequest updated = repository.save(request);
        raise(CreditEventType.CREDIT_REQUEST_DECIDED, updated);
        return toDTO(updated);
    }

    // Toutes les demandes (conseiller)
    @Transactional(readOnly = true)
    public List<CreditRequestResponseDTO> getAllRequests() {
        return repository.findAllByOrderBySubmissionDateDesc()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // Demandes déposées pendant une période (bornes facultatives)
    @Transactional(readOnly = true)
    public List<CreditRequestResponseDTO> getRequestsByPeriod(
            LocalDateTime startDate, LocalDateTime endDate) {
        return findInPeriod(startDate, endDate).stream().map(this::toDTO).toList();
    }

    private List<CreditRequest> findInPeriod(LocalDateTime startDate, LocalDateTime endDate) {
        LocalDateTime start = startDate != null ? startDate : LocalDateTime.of(1970, 1, 1, 0, 0);
        LocalDateTime end = endDate != null ? endDate : LocalDateTime.of(9999, 12, 31, 23, 59);
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
        }
        return repository.findBySubmissionDateBetweenOrderBySubmissionDateDesc(start, end);
    }

    // Indicateurs du tableau de bord conseiller (les deux canaux confondus)
    @Transactional(readOnly = true)
    public CreditDashboardDTO getDashboard(LocalDateTime startDate, LocalDateTime endDate) {

        List<CreditRequest> requests = findInPeriod(startDate, endDate);

        long pending = countByStatus(requests, CreditRequestStatus.PENDING);
        long accepted = countByStatus(requests, CreditRequestStatus.ACCEPTED);
        long rejected = countByStatus(requests, CreditRequestStatus.REJECTED);

        // Délai moyen calculé en secondes puis converti en heures
        double averageHours = requests.stream()
                .filter(r -> r.getDecisionDate() != null)
                .mapToLong(r -> Duration.between(r.getSubmissionDate(), r.getDecisionDate()).toSeconds())
                .average()
                .orElse(0.0) / 3600.0;

        return new CreditDashboardDTO(pending, accepted, rejected, averageHours);
    }

    private long countByStatus(List<CreditRequest> requests, CreditRequestStatus status) {
        return requests.stream().filter(r -> r.getStatus() == status).count();
    }
}
