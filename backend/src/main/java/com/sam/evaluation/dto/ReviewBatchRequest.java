package com.sam.evaluation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;

public record ReviewBatchRequest(@NotEmpty List<@NotNull @Valid Item> items) {

    public record Item(
            @NotNull @Positive Long applicationId,
            @NotNull @PositiveOrZero Integer version,
            @DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal finalPoints) {
    }
}
