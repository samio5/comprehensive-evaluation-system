package com.sam.evaluation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ScoreEntryView {

    private ScoreEntryView() {}

    public record ClassOption(Long id, String name) {}

    public record StudentScore(Long studentId, String studentNumber, String name, BigDecimal academicScore) {}

    public record Deduction(Long id, String studentNumber, String studentName, String categoryName,
                            BigDecimal points, String reason, Long enteredBy, String enteredByName,
                            LocalDateTime createdAt) {}
}
