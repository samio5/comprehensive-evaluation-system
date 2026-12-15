package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sam.evaluation.common.ApplicationStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * One entry in the audit trail of an application. Maps to table {@code review_record}.
 */
@Data
@TableName("review_record")
public class ReviewRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;

    private Long reviewerId;

    /** 0 = student, 1 = class rep, 2 = advisor. */
    private Integer tier;

    /** SUBMIT, APPROVE, REJECT, RETURN or CONFIRM. */
    private String action;

    private ApplicationStatus fromStatus;

    private ApplicationStatus toStatus;

    private String comment;

    private LocalDateTime createdAt;
}
