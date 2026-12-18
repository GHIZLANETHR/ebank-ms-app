
package org.ghizlane.creditservice.controllers;

import org.ghizlane.creditservice.dto.CreateCreditRequestDTO;
import org.ghizlane.creditservice.dto.CreditDecisionDTO;
import org.ghizlane.creditservice.dto.CreditRequestResponseDTO;
import org.ghizlane.creditservice.dto.CreditDashboardDTO;
import org.ghizlane.creditservice.enums.CreditRequestSource;
import org.ghizlane.creditservice.services.CreditRequestService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
@CrossOrigin(origins = "http://localhost:4200")
public class CreditRequestController {

    private final CreditRequestService service;

    public CreditRequestController(CreditRequestService service) {
        this.service = service;
    }

    // Déposer une demande depuis Angular
    @PostMapping
    public CreditRequestResponseDTO createRequest(
            @Valid @RequestBody CreateCreditRequestDTO dto) {

        // Identité temporaire pour les tests.
        // Elle sera remplacée par l'identité Keycloak.
        String customerSubject = "test-client-1";

        return service.createRequest(
                dto,
                customerSubject,
                CreditRequestSource.ANGULAR
        );
    }

    // Consulter les demandes du client connecté
    @GetMapping("/me")
    public List<CreditRequestResponseDTO> getMyRequests() {

        // Identité temporaire pour les tests.
        String customerSubject = "test-client-1";

        return service.getMyRequests(customerSubject);
    }

    // Consulter toutes les demandes (conseiller)
    @GetMapping
    public List<CreditRequestResponseDTO> getAllRequests() {
        return service.getAllRequests();
    }

    // Accepter ou refuser une demande
    @PatchMapping("/{reference}/decision")
    public CreditRequestResponseDTO makeDecision(
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionDTO dto) {

        return service.makeDecision(reference, dto);
    }

    // Filtrer les demandes par période de dépôt
    @GetMapping("/period")
    public List<CreditRequestResponseDTO> getRequestsByPeriod(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return service.getRequestsByPeriod(startDate, endDate);
    }

    // Tableau de bord conseiller
    @GetMapping("/dashboard")
    public CreditDashboardDTO getDashboard(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return service.getDashboard(startDate, endDate);
    }
}
