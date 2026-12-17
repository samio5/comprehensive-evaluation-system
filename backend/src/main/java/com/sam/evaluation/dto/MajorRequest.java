package com.sam.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body for creating or renaming a major.
 */
public record MajorRequest(@NotBlank @Size(max = 64) String name) {
}
