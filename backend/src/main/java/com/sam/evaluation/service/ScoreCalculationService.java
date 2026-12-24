package com.sam.evaluation.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.CategoryType;
import com.sam.evaluation.common.ScoreMode;
import com.sam.evaluation.dto.ScoreResultView.Item;
import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.entity.ScoreSummary;
import com.sam.evaluation.mapper.EvalPeriodMapper;
import com.sam.evaluation.mapper.ScoreSummaryMapper;
import com.sam.evaluation.mapper.ScoreSummaryMapper.CalculationItem;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ScoreCalculationService {
    private final EvalPeriodMapper periods;
    private final ScoreSummaryMapper summaries;
    private final ObjectMapper objectMapper;

    public ScoreCalculationService(EvalPeriodMapper periods, ScoreSummaryMapper summaries, ObjectMapper objectMapper) {
        this.periods = periods;
        this.summaries = summaries;
        this.objectMapper = objectMapper;
    }

    // Writers of a period's snapshots acquire this row lock before changing a review or publishing.
    EvalPeriod lockPeriod(Long periodId) {
        EvalPeriod period = periods.lockById(periodId);
        if (period == null) {
            throw BusinessException.notFound("Period not found");
        }
        return period;
    }

    void refreshClasses(EvalPeriod period, Collection<Long> classIds) {
        refresh(period, classIds, null);
    }

    void refreshStudents(EvalPeriod period, Map<Long, Long> studentClasses) {
        refresh(period, Set.copyOf(studentClasses.values()), studentClasses.keySet());
    }

    // The caller holds the period lock and supplies the authorized classes.
    private void refresh(EvalPeriod period, Collection<Long> classIds, Collection<Long> studentIds) {
        LocalDateTime calculatedAt = LocalDateTime.now().withNano(0);
        var roster = summaries.selectCalculationItems(period.getId(), classIds, studentIds).stream()
                .collect(Collectors.groupingBy(CalculationItem::studentId, LinkedHashMap::new, Collectors.toList()));
        for (List<CalculationItem> inputs : roster.values()) {
            ScoreSummary summary = calculate(period, inputs);
            summary.setCalculatedAt(calculatedAt);
            summaries.upsert(summary);
        }
        // Ranking reads use the live window over all published peers. Only refresh stored ranks
        // for the authorized classes, including classmates affected by a student's new total.
        for (var change : summaries.selectRankChanges(period.getId(), classIds)) {
            ScoreSummary ranks = new ScoreSummary();
            ranks.setId(change.id());
            ranks.setClassRank(change.classRank());
            ranks.setMajorRank(change.majorRank());
            summaries.updateById(ranks);
        }
    }

    private ScoreSummary calculate(EvalPeriod period, List<CalculationItem> inputs) {
        List<CalculationItem> baseInputs = inputs.stream().filter(input -> input.type() == CategoryType.BASE).toList();
        CalculationItem base = baseInputs.getFirst();
        boolean weighted = period.getScoreMode() == ScoreMode.WEIGHTED;
        if (weighted && (baseInputs.size() != 1 || base.weight() == null)) {
            throw BusinessException.conflict("Weighted scoring requires one enabled academic base category");
        }

        List<Item> items = new ArrayList<>();
        items.add(item(base, weighted));
        inputs.stream().filter(input -> input.type() != CategoryType.BASE)
                .map(input -> item(input, weighted)).forEach(items::add);
        BigDecimal total = items.stream().map(Item::contribution).reduce(BigDecimal.ZERO, BigDecimal::add);
        ScoreSummary summary = new ScoreSummary();
        summary.setStudentId(base.studentId());
        summary.setPeriodId(period.getId());
        summary.setClassId(base.classId());
        summary.setMajorId(base.majorId());
        summary.setBaseScore(base.points());
        summary.setBonusScore(sumPoints(items, CategoryType.BONUS));
        summary.setDeductionScore(sumPoints(items, CategoryType.DEDUCTION));
        summary.setTotalScore(total.setScale(2, RoundingMode.HALF_UP));
        summary.setScoreMode(period.getScoreMode());
        summary.setBreakdownJson(writeItems(items));
        return summary;
    }

    private Item item(CalculationItem input, boolean weighted) {
        BigDecimal points = input.type() == CategoryType.BASE ? input.points() : input.points().min(input.maximum());
        BigDecimal weight = weighted && input.type() != CategoryType.DEDUCTION ? input.weight() : null;
        BigDecimal contribution = input.type() == CategoryType.DEDUCTION ? points.negate()
                : weight == null ? points : points.multiply(weight);
        BigDecimal rawPoints = input.type() == CategoryType.BONUS ? input.points() : null;
        return new Item(input.name(), input.type(), points, weight, contribution, rawPoints);
    }

    private BigDecimal sumPoints(List<Item> items, CategoryType type) {
        return items.stream().filter(item -> item.type() == type).map(Item::points)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String writeItems(List<Item> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not store the calculated score breakdown", e);
        }
    }
}
