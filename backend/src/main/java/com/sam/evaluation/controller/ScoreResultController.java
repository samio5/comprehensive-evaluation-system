package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.RecalculateScoreRequest;
import com.sam.evaluation.dto.ScoreResultView;
import com.sam.evaluation.security.SecurityUtils;
import com.sam.evaluation.service.ScoreResultService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/score-results")
public class ScoreResultController {
    private final ScoreResultService service;

    public ScoreResultController(ScoreResultService service) {
        this.service = service;
    }

    @GetMapping("/options")
    public Result<ScoreResultView.Options> options() {
        return Result.ok(service.options(SecurityUtils.currentUser()));
    }

    @GetMapping("/rankings")
    public Result<List<ScoreResultView.RankingRow>> rankings(@RequestParam Long periodId,
            @RequestParam(required = false) Long classId, @RequestParam(required = false) Long majorId) {
        return Result.ok(service.rankings(SecurityUtils.currentUser(), periodId, classId, majorId));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLASS_REP')")
    public Result<ScoreResultView.Breakdown> mine(@RequestParam Long periodId) {
        var actor = SecurityUtils.currentUser();
        return Result.ok(service.breakdown(actor, periodId, actor.id()));
    }

    @GetMapping("/students/{studentId}")
    public Result<ScoreResultView.Breakdown> student(@RequestParam Long periodId, @PathVariable Long studentId) {
        return Result.ok(service.breakdown(SecurityUtils.currentUser(), periodId, studentId));
    }

    @PostMapping("/recalculate")
    @PreAuthorize("hasAnyRole('ADVISOR', 'ADMIN')")
    public Result<Void> recalculate(@Valid @RequestBody RecalculateScoreRequest request) {
        service.recalculate(SecurityUtils.currentUser(), request);
        return Result.ok();
    }
}
