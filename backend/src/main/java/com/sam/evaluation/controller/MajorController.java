package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.MajorRequest;
import com.sam.evaluation.entity.Major;
import com.sam.evaluation.service.MajorService;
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
 * Admin endpoints for majors.
 */
@RestController
@RequestMapping("/api/admin/majors")
@PreAuthorize("hasRole('ADMIN')")
public class MajorController {

    private final MajorService majorService;

    public MajorController(MajorService majorService) {
        this.majorService = majorService;
    }

    @GetMapping
    public Result<List<Major>> list() {
        return Result.ok(majorService.list());
    }

    @PostMapping
    public Result<Major> create(@Valid @RequestBody MajorRequest request) {
        return Result.ok(majorService.create(request));
    }

    @PutMapping("/{id}")
    public Result<Major> update(@PathVariable Long id, @Valid @RequestBody MajorRequest request) {
        return Result.ok(majorService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        majorService.delete(id);
        return Result.ok();
    }
}
