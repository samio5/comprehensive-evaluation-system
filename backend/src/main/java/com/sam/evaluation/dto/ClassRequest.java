package com.sam.evaluation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body for creating or editing a class.
 */
public record ClassRequest(
        @NotBlank @Size(max = 64) String name,
        @NotNull Long majorId,
        @NotNull @Min(2000) @Max(2100) Integer gradeYear) {
}
