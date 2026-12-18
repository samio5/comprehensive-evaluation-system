package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.PeriodRequest;
import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.service.PeriodService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin endpoints for evaluation periods.
 */
@RestController
@RequestMapping("/api/admin/periods")
@PreAuthorize("hasRole('ADMIN')")
public class PeriodController {

    private final PeriodService periodService;

    public PeriodController(PeriodService periodService) {
        this.periodService = periodService;
    }

    @GetMapping
    public Result<List<EvalPeriod>> list() {
        return Result.ok(periodService.list());
    }

    @PostMapping
    public Result<EvalPeriod> create(@Valid @RequestBody PeriodRequest request) {
        return Result.ok(periodService.create(request));
    }

    @PutMapping("/{id}")
    public Result<EvalPeriod> update(@PathVariable Long id, @Valid @RequestBody PeriodRequest request) {
        return Result.ok(periodService.update(id, request));
    }

    @PutMapping("/{id}/activate")
    public Result<EvalPeriod> activate(@PathVariable Long id) {
        return Result.ok(periodService.activate(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        periodService.delete(id);
        return Result.ok();
    }
}
