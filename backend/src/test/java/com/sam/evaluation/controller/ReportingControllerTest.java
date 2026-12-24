package com.sam.evaluation.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.sam.evaluation.support.ApiTestSupport;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportingControllerTest extends ApiTestSupport {
    private static final String API = "/api/reports";
    private static final String RANKINGS = API + "/rankings.xlsx?periodId=1";
    private static final String STUDENT = API + "/students/4.xlsx?periodId=1";
    private static final String STATISTICS = API + "/statistics?periodId=1";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void deniesDirectRequestsAndProtectsUnassignedClassesStudentsAndMajors() throws Exception {
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        for (String url : List.of(RANKINGS + "&classId=1", STUDENT, STATISTICS)) {
            mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
            for (String actor : List.of("student", "rep")) {
                getAs(actor, url).andExpect(status().isForbidden());
            }
        }
        for (String url : List.of(RANKINGS, STATISTICS)) {
            for (String filter : List.of("&classId=2", "&classId=999", "&majorId=999")) {
                getAs("advisor", url + filter).andExpect(status().isForbidden());
            }
            getAs("admin", url + "&classId=1&majorId=1").andExpect(status().isBadRequest());
        }
        String noAccess = getAs("advisor", API + "/students/5.xlsx?periodId=1")
                .andExpect(status().isForbidden()).andReturn().getResponse().getContentAsString();
        getAs("advisor", API + "/students/999.xlsx?periodId=1").andExpect(status().isForbidden())
                .andExpect(content().string(noAccess));
        getAs("admin", API + "/statistics?periodId=999").andExpect(status().isNotFound());
        getAs("admin", API + "/statistics?periodId=wrong").andExpect(status().isBadRequest());
        getAs("admin", API + "/statistics").andExpect(status().isBadRequest());
        getAs("admin", RANKINGS).andExpect(status().isBadRequest());
    }

    @Test
    void exportsRankingRowsWithTrueTiesAndGapsAndLeavesSnapshotsUntouched() throws Exception {
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        base(3, 80);
        base(4, 100);
        base(5, 95);
        base(6, 80);
        publish("classId");
        getAs("advisor", RANKINGS + "&majorId=1").andExpect(status().isConflict());
        try (var report = workbook("advisor", STUDENT, "student-4-period-1.xlsx")) {
            assertThat(report.getSheet("Student Report").getRow(13).getCell(1).getStringCellValue())
                    .isEqualTo("Unavailable");
        }
        publish("majorId");
        // Check that the export reads the same published values as the API after a base score edit.
        jdbc.update("UPDATE base_score SET academic_score = 0 WHERE student_id = 4");
        var before = storedSummaries();
        assertRankingExport("advisor", "classId", "class", "2024 Computer Science 1", List.of(1, 2, 2));
        assertRankingExport("advisor", "majorId", "major", "Computer Science and Technology", List.of(1, 3, 3));
        assertRankingExport("admin", "majorId", "major", "Computer Science and Technology", List.of(1, 2, 3, 3));
        assertThat(storedSummaries()).isEqualTo(before);
    }

    @Test
    void exportsPublishedBreakdownWithNumericCappedAndWeightedValues() throws Exception {
        jdbc.update("UPDATE eval_period SET score_mode = 'WEIGHTED' WHERE id = 1");
        base(4, 82);
        application(4, 1, "APPROVED", 6);
        application(4, 1, "APPROVED", 4);
        application(4, 1, "APPROVED", 3);
        publish("majorId");
        var ui = payload("advisor", "/api/score-results/students/4?periodId=1");
        try (var report = workbook("advisor", STUDENT, "student-4-period-1.xlsx")) {
            var summary = report.getSheet("Student Report");
            assertThat(summary.getRow(5).getCell(1).getStringCellValue()).isEqualTo("WEIGHTED");
            var fields = List.of("baseScore", "bonusScore", "deductionScore", "totalScore", "classRank", "majorRank");
            for (int index = 0; index < fields.size(); index++) {
                assertThat(number(summary, index + 8, 1)).isEqualTo(ui.path(fields.get(index)).asDouble());
            }
            var items = report.getSheet("Breakdown");
            assertThat(number(items, 2, 2)).isEqualTo(13);
            assertThat(number(items, 2, 3)).isEqualTo(10);
            assertThat(number(items, 2, 4)).isEqualTo(0.1);
            assertThat(number(items, 2, 5)).isEqualTo(1);
        }
    }

    @Test
    void exportsLegacyRawPointsAsUnavailableWithoutChangingThePublishedScore() throws Exception {
        base(4, 82);
        application(4, 1, "APPROVED", 10);
        publish("classId");
        jdbc.update("UPDATE score_summary SET breakdown_json = ? WHERE student_id = 4", """
                [{"name":"Academic score","type":"BASE","points":82,"contribution":82},
                 {"name":"Volunteer Service","type":"BONUS","points":10,"contribution":10}]
                """);
        try (var report = workbook("admin", STUDENT, "student-4-period-1.xlsx")) {
            assertThat(number(report.getSheet("Student Report"), 11, 1)).isEqualTo(92);
            var items = report.getSheet("Breakdown");
            assertThat(items.getRow(2).getCell(2).getStringCellValue()).isEqualTo("Unavailable");
            assertThat(number(items, 2, 3)).isEqualTo(10);
        }
    }

    @Test
    void statisticsMatchPeriodScopeAndSubmittedStatusesIncludingReturned() throws Exception {
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        setupOtherPeriod();
        base(3, 59.99);
        base(4, 60);
        base(5, 100);
        base(6, 89.99);
        application(4, 1, "DRAFT", null);
        application(4, 1, "RETURNED", null);
        application(4, 1, "PENDING_ADVISOR", null);
        application(3, 1, "REJECTED", null);
        application(5, 1, "APPROVED", 0);
        application(5, 1, "PENDING_REP", null);
        application(4, 2, "PENDING_REP", null);

        getAs("advisor", STATISTICS).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedStudents").value(0))
                .andExpect(jsonPath("$.data.submittedApplications").value(4));
        publish("majorId");
        for (String filter : List.of("", "&classId=1", "&majorId=1")) {
            getAs("advisor", STATISTICS + filter).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.publishedStudents").value(3))
                    .andExpect(jsonPath("$.data.scoreDistribution[*].count").value(contains(0, 1, 1, 0, 1, 0, 0)))
                    .andExpect(jsonPath("$.data.submittedApplications").value(4))
                    .andExpect(jsonPath("$.data.applicationsByCategory[0].count").value(4))
                    .andExpect(jsonPath("$.data.reviewProgress[*].count").value(contains(1, 1, 1, 0, 1)));
        }
        getAs("admin", STATISTICS + "&majorId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedStudents").value(4))
                .andExpect(jsonPath("$.data.scoreDistribution[6].count").value(1))
                .andExpect(jsonPath("$.data.submittedApplications").value(6))
                .andExpect(jsonPath("$.data.reviewProgress[*].count").value(contains(2, 1, 1, 1, 1)));
        getAs("advisor", API + "/statistics?periodId=2&majorId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedStudents").value(0))
                .andExpect(jsonPath("$.data.submittedApplications").value(1));
        putAs("admin", "/api/admin/users/2/classes", Map.of("classIds", List.of())).andExpect(status().isOk());
        getAs("advisor", STATISTICS).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedStudents").value(0))
                .andExpect(jsonPath("$.data.submittedApplications").value(0))
                .andExpect(jsonPath("$.data.applicationsByCategory").isEmpty());
    }

    @Test
    void handlesAnEmptyPeriodWithoutPublishingResults() throws Exception {
        setupOtherPeriod();
        publish("classId");
        try (var report = workbook("advisor", API + "/rankings.xlsx?periodId=2&classId=1", "rankings-class-1-period-2.xlsx")) {
            var sheet = report.getSheet("Rankings");
            assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("Other period");
            assertThat(sheet.getRow(4).getCell(0).getStringCellValue()).startsWith("No published results");
        }
        getAs("advisor", API + "/students/4.xlsx?periodId=2").andExpect(status().isConflict());
        getAs("advisor", API + "/statistics?periodId=2").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedStudents").value(0))
                .andExpect(jsonPath("$.data.submittedApplications").value(0));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM score_summary WHERE period_id = 2", Integer.class))
                .isZero();
    }

    private void assertRankingExport(String actor, String filter, String scope, String name, List<Integer> ranks)
            throws Exception {
        var ui = payload(actor, "/api/score-results/rankings?periodId=1&" + filter + "=1");
        assertThat(ui.size()).isEqualTo(ranks.size());
        try (var report = workbook(actor, RANKINGS + "&" + filter + "=1", "rankings-" + scope + "-1-period-1.xlsx")) {
            var sheet = report.getSheet("Rankings");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo(name);
            assertThat(sheet.getLastRowNum()).isEqualTo(ranks.size() + 3);
            assertThat(sheet.getRow(4).getCell(2).getCellStyle().getWrapText()).isTrue();
            for (int index = 0; index < ranks.size(); index++) {
                int row = index + 4;
                JsonNode item = ui.get(index);
                assertThat(number(sheet, row, 0)).isEqualTo(ranks.get(index).doubleValue());
                assertThat(sheet.getRow(row).getCell(1).getStringCellValue()).isEqualTo(item.path("studentName").asText());
                assertThat(sheet.getRow(row).getCell(2).getStringCellValue()).isEqualTo(item.path("className").asText());
                var fields = List.of("baseScore", "bonusScore", "deductionScore", "totalScore");
                for (int column = 0; column < fields.size(); column++) {
                    assertThat(number(sheet, row, column + 3)).isEqualTo(item.path(fields.get(column)).asDouble());
                }
            }
        }
    }

    private JsonNode payload(String actor, String url) throws Exception {
        String response = getAs(actor, url).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data");
    }

    private XSSFWorkbook workbook(String actor, String url, String name) throws Exception {
        byte[] content = getAs(actor, url).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"" + name + "\""))
                .andExpect(header().string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        return new XSSFWorkbook(new ByteArrayInputStream(content));
    }

    private static double number(Sheet sheet, int row, int column) {
        return sheet.getRow(row).getCell(column).getNumericCellValue();
    }

    private List<Map<String, Object>> storedSummaries() {
        return jdbc.queryForList("""
                SELECT id, student_id, period_id, class_id, major_id, base_score, bonus_score, deduction_score,
                       total_score, class_rank, major_rank, calculated_at, score_mode,
                       CAST(breakdown_json AS VARCHAR) AS breakdown
                FROM score_summary ORDER BY id
                """);
    }

    private void setupOtherPeriod() {
        jdbc.update("""
                INSERT INTO eval_period (id, name, start_date, end_date, is_active, score_mode)
                VALUES (2, 'Other period', '2026-09-01', '2027-08-31', 0, 'SUM')
                """);
    }

    private void publish(String scope) throws Exception {
        postAs("admin", "/api/score-results/recalculate", Map.of("periodId", 1, scope, 1))
                .andExpect(status().isOk());
    }

    private void base(int student, double score) {
        jdbc.update("INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES (?, 1, ?, 2)",
                student, score);
    }

    private void application(int student, int period, String state, Integer points) {
        jdbc.update("""
                INSERT INTO bonus_application (student_id, period_id, category_id, rule_id, title,
                                               claimed_points, final_points, status, version)
                VALUES (?, ?, 2, 1, 'Reporting fixture', 7, ?, ?, 0)
                """, student, period, points, state);
    }
}
