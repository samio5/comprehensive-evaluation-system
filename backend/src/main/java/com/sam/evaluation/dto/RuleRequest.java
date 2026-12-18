package com.sam.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Body for creating or editing a scoring rule.
 */
public record RuleRequest(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 128) String name,
        @NotNull @DecimalMin("0") BigDecimal defaultPoints,
        @NotNull @Min(0) @Max(1) Integer enabled) {
}
