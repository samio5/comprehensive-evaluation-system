package com.sam.evaluation.dto;

import com.sam.evaluation.common.ApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One row of an application list, with the names the table shows.
 */
public record ApplicationView(
        Long id,
        Long studentId,
        String studentName,
        Long classId,
        String className,
        Long periodId,
        String periodName,
        Long categoryId,
        String categoryName,
        Long ruleId,
        String ruleName,
        String title,
        BigDecimal claimedPoints,
        BigDecimal finalPoints,
        ApplicationStatus status,
        Integer version,
        long attachmentCount,
        LocalDateTime updatedAt) {
}
