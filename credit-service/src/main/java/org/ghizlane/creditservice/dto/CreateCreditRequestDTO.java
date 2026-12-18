
package org.ghizlane.creditservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class CreateCreditRequestDTO {

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "1000.00", message = "Le montant minimum est 1000")
    private BigDecimal amount;

    @NotNull(message = "La durée est obligatoire")
    @Min(value = 1, message = "La durée minimale est 1 mois")
    @Max(value = 60, message = "La durée maximale est 60 mois")
    private Integer duration;

    public CreateCreditRequestDTO() {
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }
}
