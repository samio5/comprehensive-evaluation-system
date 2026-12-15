package com.sam.evaluation.common;

/**
 * How the total score of a period is calculated.
 * SUM: base + capped bonuses - deductions. WEIGHTED: sum of category score x weight - deductions.
 */
public enum ScoreMode {
    SUM,
    WEIGHTED
}
