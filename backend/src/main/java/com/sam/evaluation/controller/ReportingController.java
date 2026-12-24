package com.sam.evaluation.controller;

import com.sam.evaluation.common.Result;
import com.sam.evaluation.dto.StatisticsView;
import com.sam.evaluation.security.SecurityUtils;
import com.sam.evaluation.service.ReportingService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADVISOR', 'ADMIN')")
public class ReportingController {
    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportingService reports;

    public ReportingController(ReportingService reports) {
        this.reports = reports;
    }

    @GetMapping("/rankings.xlsx")
    public ResponseEntity<byte[]> rankings(@RequestParam Long periodId,
            @RequestParam(required = false) Long classId, @RequestParam(required = false) Long majorId) {
        byte[] workbook = reports.rankingWorkbook(SecurityUtils.currentUser(), periodId, classId, majorId);
        String scope = classId != null ? "class-" + classId : "major-" + majorId;
        return download(workbook, "rankings-" + scope + "-period-" + periodId + ".xlsx");
    }

    @GetMapping("/students/{studentId}.xlsx")
    public ResponseEntity<byte[]> student(@RequestParam Long periodId, @PathVariable Long studentId) {
        byte[] workbook = reports.studentWorkbook(SecurityUtils.currentUser(), periodId, studentId);
        return download(workbook, "student-" + studentId + "-period-" + periodId + ".xlsx");
    }

    @GetMapping("/statistics")
    public Result<StatisticsView> statistics(@RequestParam Long periodId,
            @RequestParam(required = false) Long classId, @RequestParam(required = false) Long majorId) {
        return Result.ok(reports.statistics(SecurityUtils.currentUser(), periodId, classId, majorId));
    }

    private ResponseEntity<byte[]> download(byte[] workbook, String filename) {
        return ResponseEntity.ok().contentType(XLSX).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(workbook);
    }
}
