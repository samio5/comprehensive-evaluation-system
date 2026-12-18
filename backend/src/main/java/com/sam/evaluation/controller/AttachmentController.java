package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.ApplicationDetail;
import com.sam.evaluation.security.SecurityUtils;
import com.sam.evaluation.service.AttachmentService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * Uploading, viewing and removing proof files of applications.
 */
@RestController
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping("/api/applications/{applicationId}/attachments")
    public Result<ApplicationDetail.AttachmentView> upload(@PathVariable Long applicationId,
                                                           @RequestParam("file") MultipartFile file) {
        return Result.ok(attachmentService.upload(SecurityUtils.currentUser(), applicationId, file));
    }

    /** Sends the file inline, so the browser can show PDFs and images directly. */
    @GetMapping("/api/attachments/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        AttachmentService.StoredFile file = attachmentService.load(SecurityUtils.currentUser(), id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(file.attachment().getOriginalName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.attachment().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new FileSystemResource(file.path()));
    }

    @DeleteMapping("/api/attachments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        attachmentService.delete(SecurityUtils.currentUser(), id);
        return Result.ok();
    }
}
