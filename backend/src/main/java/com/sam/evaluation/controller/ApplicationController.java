package com.sam.evaluation.controller;

import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.ApplicationDetail;
import com.sam.evaluation.dto.ApplicationRequest;
import com.sam.evaluation.dto.ApplicationView;
import com.sam.evaluation.service.ApplicationService;
import com.sam.evaluation.service.AttachmentService;
import com.sam.evaluation.security.SecurityUtils;
import jakarta.validation.Valid;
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
 * Endpoints for a student's own bonus applications and for reading one application's detail.
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final AttachmentService attachmentService;

    public ApplicationController(ApplicationService applicationService, AttachmentService attachmentService) {
        this.applicationService = applicationService;
        this.attachmentService = attachmentService;
    }

    @GetMapping("/mine")
    public Result<List<ApplicationView>> mine(@RequestParam(required = false) ApplicationStatus status,
                                              @RequestParam(required = false) Long categoryId,
                                              @RequestParam(required = false) String keyword) {
        return Result.ok(applicationService.listMine(SecurityUtils.currentUser(), status, categoryId, keyword));
    }

    @GetMapping("/{id}")
    public Result<ApplicationDetail> detail(@PathVariable Long id) {
        return Result.ok(applicationService.detail(SecurityUtils.currentUser(), id));
    }

    @PostMapping
    public Result<ApplicationDetail> create(@Valid @RequestBody ApplicationRequest request) {
        return Result.ok(applicationService.create(SecurityUtils.currentUser(), request));
    }

    @PutMapping("/{id}")
    public Result<ApplicationDetail> update(@PathVariable Long id, @Valid @RequestBody ApplicationRequest request) {
        return Result.ok(applicationService.update(SecurityUtils.currentUser(), id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        attachmentService.deleteFiles(applicationService.delete(SecurityUtils.currentUser(), id));
        return Result.ok();
    }

    @PostMapping("/{id}/submit")
    public Result<ApplicationDetail> submit(@PathVariable Long id) {
        return Result.ok(applicationService.submit(SecurityUtils.currentUser(), id));
    }
}
