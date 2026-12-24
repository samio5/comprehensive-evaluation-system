package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sam.evaluation.common.ScoreMode;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * The calculated total score and rankings of a student for one period. Maps to table {@code score_summary}.
 */
@Data
@TableName("score_summary")
public class ScoreSummary {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long periodId;

    private Long classId;

    private Long majorId;

    private BigDecimal baseScore;

    private BigDecimal bonusScore;

    private BigDecimal deductionScore;

    private BigDecimal totalScore;

    private Integer classRank;

    private Integer majorRank;

    private LocalDateTime calculatedAt;
    private ScoreMode scoreMode;
    private String breakdownJson;
}
