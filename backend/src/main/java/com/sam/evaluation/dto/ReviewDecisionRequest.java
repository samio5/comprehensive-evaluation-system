package com.sam.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ReviewDecisionRequest(
        @NotNull Action action,
        @NotNull @PositiveOrZero Integer version,
        @Size(max = 500) String comment,
        @DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal finalPoints) {

    public enum Action {
        APPROVE, CONFIRM, RETURN, REJECT
    }
}
