package com.sam.evaluation.dto;

import com.sam.evaluation.common.ApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything the detail and edit pages show: the application, its proof files and its history.
 */
public record ApplicationDetail(
        Long id,
        Long studentId,
        String studentName,
        Long classId,
        String className,
        Long periodId,
        String periodName,
        Long categoryId,
        String categoryName,
        BigDecimal categoryMaxPoints,
        Long ruleId,
        String ruleName,
        BigDecimal ruleDefaultPoints,
        String title,
        String description,
        BigDecimal claimedPoints,
        BigDecimal finalPoints,
        ApplicationStatus status,
        Integer version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<AttachmentView> attachments,
        List<ReviewView> reviews) {

    /** A proof file without its location on the server's disk. */
    public record AttachmentView(Long id, String originalName, Long fileSize, String contentType,
                                 LocalDateTime createdAt) {
    }

    /** The reviewer name is the current account name when no event-time name was recorded. */
    public record ReviewView(Long id, Long reviewerId, String reviewerName, boolean reviewerNameRecorded,
                             Integer tier, String action,
                             ApplicationStatus fromStatus, ApplicationStatus toStatus, String comment,
                             LocalDateTime createdAt) {
    }
}
