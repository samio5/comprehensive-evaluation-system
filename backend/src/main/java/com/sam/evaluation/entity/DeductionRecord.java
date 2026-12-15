package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A disciplinary deduction for a student. Maps to table {@code deduction_record}.
 */
@Data
@TableName("deduction_record")
public class DeductionRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long periodId;

    private Long categoryId;

    /** Positive number that is subtracted from the total. */
    private BigDecimal points;

    private String reason;

    private Long enteredBy;

    private LocalDateTime createdAt;
}
