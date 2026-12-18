package org.ghizlane.creditservice.controllers;

import jakarta.validation.Valid;
import org.ghizlane.creditservice.dto.CreateCreditRequestDTO;
import org.ghizlane.creditservice.dto.CreditDashboardDTO;
import org.ghizlane.creditservice.dto.CreditDecisionDTO;
import org.ghizlane.creditservice.dto.CreditRequestResponseDTO;
import org.ghizlane.creditservice.enums.CreditRequestSource;
import org.ghizlane.creditservice.services.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/credit-requests")
public class CreditRequestController {

    private final CreditRequestService service;

    public CreditRequestController(CreditRequestService service) {
        this.service = service;
    }

    // Déposer une demande depuis Angular (client connecté)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequestResponseDTO createRequest(
            @Valid @RequestBody CreateCreditRequestDTO dto,
            @AuthenticationPrincipal Jwt jwt) {

        return service.createRequest(
                dto,
                jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"),
                CreditRequestSource.ANGULAR
        );
    }

    // Consulter uniquement les demandes du client connecté
    @GetMapping("/me")
    public List<CreditRequestResponseDTO> getMyRequests(@AuthenticationPrincipal Jwt jwt) {
        return service.getMyRequests(jwt.getSubject());
    }

    // Toutes les demandes (conseiller)
    @GetMapping
    public List<CreditRequestResponseDTO> getAllRequests() {
        return service.getAllRequests();
    }

    // Filtrer les demandes par période de dépôt (conseiller)
    @GetMapping("/period")
    public List<CreditRequestResponseDTO> getRequestsByPeriod(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        return service.getRequestsByPeriod(startDate, endDate);
    }

    // Tableau de bord conseiller
    @GetMapping("/dashboard")
    public CreditDashboardDTO getDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        return service.getDashboard(startDate, endDate);
    }

    // Détail d'une demande : le client ne voit que les siennes
    @GetMapping("/{reference}")
    public CreditRequestResponseDTO getByReference(
            @PathVariable String reference,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        boolean advisor = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADVISOR"));
        return service.getByReference(reference, jwt.getSubject(), advisor);
    }

    // Accepter ou refuser une demande (conseiller)
    @PatchMapping("/{reference}/decision")
    public CreditRequestResponseDTO makeDecision(
            @PathVariable String reference,
            @Valid @RequestBody CreditDecisionDTO dto) {
        return service.makeDecision(reference, dto);
    }
}
