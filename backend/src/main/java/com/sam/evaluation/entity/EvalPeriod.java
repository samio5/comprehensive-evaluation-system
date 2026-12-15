package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sam.evaluation.common.ScoreMode;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * An evaluation period, usually one academic year. Maps to table {@code eval_period}.
 */
@Data
@TableName("eval_period")
public class EvalPeriod {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private LocalDate startDate;

    private LocalDate endDate;

    /** 1 for the single active period. */
    private Integer isActive;

    private ScoreMode scoreMode;

    private LocalDateTime createdAt;
}
