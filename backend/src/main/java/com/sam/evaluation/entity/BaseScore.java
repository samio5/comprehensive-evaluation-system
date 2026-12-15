package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A student's base academic score for one period. Maps to table {@code base_score}.
 */
@Data
@TableName("base_score")
public class BaseScore {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long periodId;

    private BigDecimal academicScore;

    private Long enteredBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
