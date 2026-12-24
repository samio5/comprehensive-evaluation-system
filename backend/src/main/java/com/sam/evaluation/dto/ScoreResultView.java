package com.sam.evaluation.dto;

import com.sam.evaluation.common.CategoryType;
import com.sam.evaluation.common.ScoreMode;
import com.sam.evaluation.entity.EvalPeriod;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ScoreResultView {
    private ScoreResultView() {}

    public record ClassOption(Long id, String name, Long majorId, String majorName) {}

    public record Options(Long activePeriodId, List<EvalPeriod> periods, List<ClassOption> classes) {}

    public record RankingRow(Long studentId, String studentName, String className,
                             BigDecimal baseScore, BigDecimal bonusScore, BigDecimal deductionScore,
                             BigDecimal totalScore, int ranking) {}

    // Raw points are available for bonus items published with CR-6A.
    public record Item(String name, CategoryType type, BigDecimal points, BigDecimal weight,
                       BigDecimal contribution, BigDecimal rawPoints) {}

    public record Breakdown(Long studentId, String studentName, String className, Long periodId,
                            ScoreMode scoreMode, BigDecimal baseScore, BigDecimal bonusScore,
                            BigDecimal deductionScore, BigDecimal totalScore, int classRank,
                            Integer majorRank, LocalDateTime calculatedAt, List<Item> items) {}
}
