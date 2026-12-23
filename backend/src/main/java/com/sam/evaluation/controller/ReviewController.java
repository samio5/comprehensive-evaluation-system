package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.ReviewBatchRequest;
import com.sam.evaluation.dto.ReviewDecisionRequest;
import com.sam.evaluation.dto.ReviewQueueView;
import com.sam.evaluation.security.SecurityUtils;
import com.sam.evaluation.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/review")
@PreAuthorize("hasAnyRole('CLASS_REP', 'ADVISOR')")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public Result<ReviewQueueView> queue(@RequestParam(required = false) Long classId) {
        return Result.ok(reviewService.queue(SecurityUtils.currentUser(), classId));
    }

    @PostMapping("/{id}/decision")
    public Result<Void> decide(@PathVariable Long id, @Valid @RequestBody ReviewDecisionRequest request) {
        reviewService.decide(SecurityUtils.currentUser(), id, request);
        return Result.ok();
    }

    @PostMapping("/batch-confirm")
    @PreAuthorize("hasRole('ADVISOR')")
    public Result<Void> confirmBatch(@Valid @RequestBody ReviewBatchRequest request) {
        reviewService.confirmBatch(SecurityUtils.currentUser(), request);
        return Result.ok();
    }
}
