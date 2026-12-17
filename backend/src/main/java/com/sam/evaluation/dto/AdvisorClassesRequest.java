package com.sam.evaluation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * The full list of classes an advisor is responsible for. Replaces the previous list.
 */
public record AdvisorClassesRequest(@NotNull List<Long> classIds) {
}
