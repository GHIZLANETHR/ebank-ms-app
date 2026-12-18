
package org.ghizlane.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.ghizlane.creditservice.enums.CreditRequestStatus;

public class CreditDecisionDTO {

    @NotNull(message = "La décision est obligatoire")
    private CreditRequestStatus status;

    @NotBlank(message = "Le motif est obligatoire")
    @Size(max = 1000, message = "Le motif ne doit pas dépasser 1000 caractères")
    private String reason;

    public CreditDecisionDTO() {
    }

    public CreditRequestStatus getStatus() {
        return status;
    }

    public void setStatus(CreditRequestStatus status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
