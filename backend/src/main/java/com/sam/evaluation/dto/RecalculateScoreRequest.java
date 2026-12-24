package com.sam.evaluation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RecalculateScoreRequest(@NotNull @Positive Long periodId,
                                      @Positive Long classId, @Positive Long majorId) {}
