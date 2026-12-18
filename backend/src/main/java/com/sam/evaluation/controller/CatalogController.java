package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.CatalogView;
import com.sam.evaluation.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only lists for any logged-in user: periods, categories and rules.
 */
@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CategoryService categoryService;

    public CatalogController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public Result<CatalogView> catalog() {
        return Result.ok(categoryService.catalog());
    }
}
