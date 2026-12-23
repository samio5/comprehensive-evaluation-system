package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.sam.evaluation.common.ApplicationStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A student's application for bonus points. Maps to table {@code bonus_application}.
 */
@Data
@TableName("bonus_application")
public class BonusApplication {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long periodId;

    private Long categoryId;

    private Long ruleId;

    private String title;

    private String description;

    private BigDecimal claimedPoints;

    /** Set by the advisor when the application is confirmed. */
    private BigDecimal finalPoints;

    private ApplicationStatus status;

    /** Optimistic lock: an update with an old version changes no rows. */
    @Version
    private Integer version;

    private LocalDateTime createdAt;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime updatedAt;
}
