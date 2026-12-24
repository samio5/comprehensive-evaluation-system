package com.sam.evaluation.dto;

import com.sam.evaluation.common.ApplicationStatus;

import java.util.List;

public record StatisticsView(long publishedStudents, List<ScoreBucket> scoreDistribution,
                             long submittedApplications, List<CategoryCount> applicationsByCategory,
                             List<StatusCount> reviewProgress) {
    public record ScoreBucket(String label, long count) {}
    public record CategoryCount(Long categoryId, String name, long count) {}
    public record StatusCount(ApplicationStatus status, long count) {}
}
