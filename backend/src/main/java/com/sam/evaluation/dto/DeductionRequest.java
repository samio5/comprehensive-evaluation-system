package com.sam.evaluation.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DeductionRequest(
        @NotNull @Positive Long studentId,
        @NotNull @Positive Long categoryId,
        @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal points,
        @NotBlank @Size(max = 255) String reason
) {}
