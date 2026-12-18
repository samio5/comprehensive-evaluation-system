package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.CategoryRequest;
import com.sam.evaluation.dto.RuleRequest;
import com.sam.evaluation.entity.EvalCategory;
import com.sam.evaluation.entity.ScoreRule;
import com.sam.evaluation.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin endpoints for evaluation categories and scoring rules.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/categories")
    public Result<List<EvalCategory>> listCategories() {
        return Result.ok(categoryService.listCategories());
    }

    @PostMapping("/categories")
    public Result<EvalCategory> createCategory(@Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public Result<EvalCategory> updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return Result.ok();
    }

    @GetMapping("/rules")
    public Result<List<ScoreRule>> listRules(@RequestParam(required = false) Long categoryId) {
        return Result.ok(categoryService.listRules(categoryId));
    }

    @PostMapping("/rules")
    public Result<ScoreRule> createRule(@Valid @RequestBody RuleRequest request) {
        return Result.ok(categoryService.createRule(request));
    }

    @PutMapping("/rules/{id}")
    public Result<ScoreRule> updateRule(@PathVariable Long id, @Valid @RequestBody RuleRequest request) {
        return Result.ok(categoryService.updateRule(id, request));
    }

    @DeleteMapping("/rules/{id}")
    public Result<Void> deleteRule(@PathVariable Long id) {
        categoryService.deleteRule(id);
        return Result.ok();
    }
}
