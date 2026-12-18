package com.sam.evaluation.dto;

import com.sam.evaluation.common.ScoreMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Body for creating or editing an evaluation period. Activation has its own endpoint.
 */
public record PeriodRequest(
        @NotBlank @Size(max = 64) String name,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull ScoreMode scoreMode) {
}
