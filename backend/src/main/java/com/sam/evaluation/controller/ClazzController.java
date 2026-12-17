package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.ClassRequest;
import com.sam.evaluation.dto.ClassView;
import com.sam.evaluation.service.ClazzService;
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
 * Admin endpoints for classes.
 */
@RestController
@RequestMapping("/api/admin/classes")
@PreAuthorize("hasRole('ADMIN')")
public class ClazzController {

    private final ClazzService clazzService;

    public ClazzController(ClazzService clazzService) {
        this.clazzService = clazzService;
    }

    @GetMapping
    public Result<List<ClassView>> list() {
        return Result.ok(clazzService.list());
    }

    @PostMapping
    public Result<ClassView> create(@Valid @RequestBody ClassRequest request) {
        return Result.ok(clazzService.create(request));
    }

    @PutMapping("/{id}")
    public Result<ClassView> update(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return Result.ok(clazzService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        clazzService.delete(id);
        return Result.ok();
    }
}
