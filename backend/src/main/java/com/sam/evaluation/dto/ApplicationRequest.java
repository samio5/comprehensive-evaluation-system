package com.sam.evaluation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Body for creating or editing a bonus application.
 *
 * @param version required when editing: the version the client loaded (optimistic lock)
 */
public record ApplicationRequest(
        @NotNull Long categoryId,
        @NotNull Long ruleId,
        @NotBlank @Size(max = 128) String title,
        @Size(max = 1000) String description,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("1000") @Digits(integer = 4, fraction = 2)
        BigDecimal claimedPoints,
        Integer version) {
}
