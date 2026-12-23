package com.sam.evaluation.dto;

import java.util.List;

public record BaseScoreImportResult(int saved, int unchanged, List<RowError> errors) {

    public record RowError(int row, String message) {}
}
