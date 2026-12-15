package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * A scoring rule inside a category, with its default points. Maps to table {@code score_rule}.
 */
@Data
@TableName("score_rule")
public class ScoreRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String name;

    private BigDecimal defaultPoints;

    private Integer enabled;
}
