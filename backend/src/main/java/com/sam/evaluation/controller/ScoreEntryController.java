package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.BaseScoreImportResult;
import com.sam.evaluation.dto.BaseScoreRequest;
import com.sam.evaluation.dto.DeductionRequest;
import com.sam.evaluation.dto.ScoreEntryView.ClassOption;
import com.sam.evaluation.dto.ScoreEntryView.Deduction;
import com.sam.evaluation.dto.ScoreEntryView.StudentScore;
import com.sam.evaluation.security.SecurityUtils;
import com.sam.evaluation.service.ScoreEntryService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/score-entry")
@PreAuthorize("hasAnyRole('ADVISOR', 'ADMIN')")
public class ScoreEntryController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private final ScoreEntryService scoreEntryService;

    public ScoreEntryController(ScoreEntryService scoreEntryService) {
        this.scoreEntryService = scoreEntryService;
    }

    @GetMapping("/classes")
    public Result<List<ClassOption>> classes() {
        return Result.ok(scoreEntryService.classes(SecurityUtils.currentUser()));
    }

    @GetMapping("/base-scores")
    public Result<List<StudentScore>> roster(@RequestParam Long classId, @RequestParam Long periodId) {
        return Result.ok(scoreEntryService.roster(SecurityUtils.currentUser(), classId, periodId));
    }

    @PutMapping("/base-scores")
    public Result<Void> saveScores(@RequestParam Long classId, @RequestParam Long periodId,
                                   @Valid @RequestBody BaseScoreRequest request) {
        scoreEntryService.saveScores(SecurityUtils.currentUser(), classId, periodId, request);
        return Result.ok();
    }

    @GetMapping("/base-scores/template")
    public ResponseEntity<byte[]> template(@RequestParam Long classId, @RequestParam Long periodId) {
        byte[] workbook = scoreEntryService.template(SecurityUtils.currentUser(), classId, periodId);
        return ResponseEntity.ok().contentType(XLSX).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("base-scores-class-" + classId + "-period-" + periodId + ".xlsx").build().toString())
                .body(workbook);
    }

    @PostMapping(value = "/base-scores/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Result<BaseScoreImportResult>> importScores(
            @RequestParam Long classId, @RequestParam Long periodId,
            @RequestParam(defaultValue = "false") boolean overwrite, @RequestPart MultipartFile file) {
        BaseScoreImportResult result = scoreEntryService.importScores(
                SecurityUtils.currentUser(), classId, periodId, file, overwrite);
        if (!result.errors().isEmpty()) {
            return ResponseEntity.badRequest().body(new Result<>(400, "Import failed. No scores were saved.", result));
        }
        return ResponseEntity.ok(Result.ok(result));
    }

    @GetMapping("/deductions")
    public Result<List<Deduction>> deductions(@RequestParam Long classId, @RequestParam Long periodId) {
        return Result.ok(scoreEntryService.deductions(SecurityUtils.currentUser(), classId, periodId));
    }

    @PostMapping("/deductions")
    public Result<Void> addDeduction(@RequestParam Long classId, @RequestParam Long periodId,
                                     @Valid @RequestBody DeductionRequest request) {
        scoreEntryService.addDeduction(SecurityUtils.currentUser(), classId, periodId, request);
        return Result.ok();
    }
}
