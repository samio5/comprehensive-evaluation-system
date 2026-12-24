package com.sam.evaluation.dto;

import com.sam.evaluation.common.CategoryType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Body for creating or editing an evaluation category.
 */
public record CategoryRequest(
        @NotBlank @Size(max = 64) String name,
        @NotNull CategoryType type,
        @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal weight,
        @NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal maxPoints,
        @NotNull @Min(0) @Max(999) Integer sortOrder,
        @NotNull @Min(0) @Max(1) Integer enabled) {
}
