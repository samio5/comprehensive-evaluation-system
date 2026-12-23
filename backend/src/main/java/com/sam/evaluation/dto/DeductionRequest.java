package com.sam.evaluation.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DeductionRequest(
        @NotNull @Positive Long studentId,
        @NotNull @Positive Long categoryId,
        @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal points,
        @NotNull @Size(max = 255)
        @Pattern(regexp = "(?sU).*[^\\s\\p{Cc}].*", message = "must contain a character other than whitespace or a control character")
        String reason
) {}
