package com.sam.evaluation.dto;

import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.entity.ScoreRule;

import java.math.BigDecimal;
import java.util.List;

/**
 * Everything the application form and the filters need: the active period, all periods, and the
 * enabled categories with their enabled rules.
 */
public record CatalogView(EvalPeriod activePeriod, List<EvalPeriod> periods, List<Category> categories) {

    /** An enabled category with its enabled rules. */
    public record Category(Long id, String name, String type, BigDecimal maxPoints, List<ScoreRule> rules) {
    }
}
