package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ScoreEntryControllerTest extends ApiTestSupport {

    private static final String ROOT = "/api/score-entry";
    private static final String CLASS_ONE = "?classId=1&periodId=1";
    private static final String CLASS_TWO = "?classId=2&periodId=1";
    private static final String OTHER_PERIOD = "?classId=1&periodId=2";
    private static final String SCORES = ROOT + "/base-scores";
    private static final String DEDUCTIONS = ROOT + "/deductions";
    private static final String TEMPLATE = SCORES + "/template";

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepareScoreData() {
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        jdbc.update("INSERT INTO eval_period (id, name, start_date, end_date) VALUES "
                + "(2, 'Previous academic year', '2024-09-01', '2025-08-31')");
        jdbc.update("INSERT INTO eval_category (id, name, type, max_points, enabled) VALUES "
                + "(3, 'Discipline', 'DEDUCTION', 10, 1), (4, 'Former discipline', 'DEDUCTION', 10, 0)");
        jdbc.update("INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES (4, 1, 82, 2)");
        jdbc.update("INSERT INTO deduction_record (student_id, period_id, category_id, points, reason, entered_by) "
                + "VALUES (4, 1, 4, 5, 'Existing disciplinary record', 2)");
    }

    @Test
    void rosterReadsExistingMissingAndZeroAndKeepsPeriodsSeparate() throws Exception {
        getAs("advisor", SCORES + CLASS_ONE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[2].studentNumber").value("student"))
                .andExpect(jsonPath("$.data[2].academicScore").value(82.0))
                .andExpect(jsonPath("$.data[1].studentNumber").value("rep"))
                .andExpect(jsonPath("$.data[1].academicScore").isEmpty());
        putAs("advisor", SCORES + OTHER_PERIOD, scores(item(4, "0"), item(3, "100")))
                .andExpect(status().isOk());
        putAs("admin", SCORES + CLASS_ONE, scores(item(4, "92.75"))).andExpect(status().isOk());
        assertThat(score(4, 1)).isEqualByComparingTo("92.75");
        assertThat(score(4, 2)).isEqualByComparingTo("0");
        assertThat(score(3, 2)).isEqualByComparingTo("100");
        assertThat(jdbc.queryForObject("SELECT entered_by FROM base_score WHERE student_id = 4 AND period_id = 1",
                Long.class)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM base_score WHERE student_id = 4", Integer.class)).isEqualTo(2);
    }

    @Test
    void directRoleAndClassAccessIsCheckedForAllEndpoints() throws Exception {
        mockMvc.perform(get(SCORES + CLASS_ONE)).andExpect(status().isUnauthorized());
        for (String role : List.of("student", "rep")) {
            for (String url : List.of(ROOT + "/classes", SCORES + CLASS_ONE, TEMPLATE + CLASS_ONE, DEDUCTIONS + CLASS_ONE)) {
                getAs(role, url).andExpect(status().isForbidden());
            }
            putAs(role, SCORES + CLASS_ONE, scores(item(4, "90"))).andExpect(status().isForbidden());
            postAs(role, DEDUCTIONS + CLASS_ONE, deduction(4, 3, "1.25", "Incident")).andExpect(status().isForbidden());
            upload(role, CLASS_ONE, false, new byte[]{1}).andExpect(status().isForbidden());
        }
        getAs("advisor", ROOT + "/classes").andExpect(jsonPath("$.data.length()").value(1));
        getAs("admin", ROOT + "/classes").andExpect(jsonPath("$.data.length()").value(2));
        getAs("admin", SCORES + CLASS_TWO).andExpect(jsonPath("$.data[0].studentNumber").value("stu2"));
        for (String url : List.of(SCORES, TEMPLATE, DEDUCTIONS)) {
            getAs("advisor", url + CLASS_TWO).andExpect(status().isForbidden());
        }
        putAs("advisor", SCORES + CLASS_TWO, scores(item(5, "90"))).andExpect(status().isForbidden());
        upload("advisor", CLASS_TWO, false, new byte[]{1}).andExpect(status().isForbidden());
        postAs("advisor", DEDUCTIONS + CLASS_TWO, deduction(5, 3, "1.25", "Incident")).andExpect(status().isForbidden());
        getAs("admin", SCORES + "?classId=1&periodId=999").andExpect(status().isNotFound());
        getAs("admin", SCORES + "?classId=1").andExpect(status().isBadRequest());
    }

    @Test
    void advisorWithNoAssignedClassesHasNoRoster() throws Exception {
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2");
        getAs("advisor", ROOT + "/classes").andExpect(jsonPath("$.data").isEmpty());
        getAs("advisor", SCORES + CLASS_ONE).andExpect(status().isForbidden());
    }

    @Test
    void validatesAllManualRowsBeforeSaving() throws Exception {
        for (String value : List.of("-0.01", "100.01", "1.001", "bad")) {
            putAs("advisor", SCORES + CLASS_ONE, scores(item(4, "90"), item(3, value)))
                    .andExpect(status().isBadRequest());
        }
        putAs("advisor", SCORES + CLASS_ONE, scores(Map.of("studentId", 4))).andExpect(status().isBadRequest());
        putAs("advisor", SCORES + CLASS_ONE, scores(item(4, "90"), item(4, "91"))).andExpect(status().isBadRequest());
        for (int id : List.of(1, 5, 999)) {
            putAs("advisor", SCORES + CLASS_ONE, scores(item(4, "90"), item(id, "90")))
                    .andExpect(status().isForbidden());
        }
        assertThat(score(4, 1)).isEqualByComparingTo("82");
    }

    @Test
    void templateContainsOnlyScopedStudentNumbersAndRoundTrips() throws Exception {
        byte[] template = getAs("advisor", TEMPLATE + CLASS_ONE).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(template));
             var updated = new ByteArrayOutputStream()) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("1");
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("Student no.");
            assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("disabled");
            assertThat(sheet.getRow(3).getCell(0).getStringCellValue()).isEqualTo("rep");
            assertThat(sheet.getRow(4).getCell(0).getStringCellValue()).isEqualTo("student");
            assertThat(sheet.getLastRowNum()).isEqualTo(4);
            assertThat(sheet.getRow(4).getCell(1)).isNull();
            sheet.getRow(3).createCell(1).setCellValue(0);
            workbook.write(updated);
            upload("advisor", CLASS_ONE, false, updated.toByteArray()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.saved").value(1));
        }
        assertThat(score(3, 1)).isEqualByComparingTo("0");
        assertThat(score(4, 1)).isEqualByComparingTo("82");
    }

    @Test
    void rejectsBadRowsTogetherWithoutWritingAndCorrectedRetrySucceeds() throws Exception {
        byte[] bad = workbook(1, 1, row("rep", 55.25), row("stu2", 88), row("unknown", 15),
                row("rep", 44), row("disabled", "12.345"), row("student", "absent"));
        upload("advisor", CLASS_ONE, true, bad).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.saved").value(0))
                .andExpect(jsonPath("$.data.errors[*].row", contains(4, 5, 6, 7, 8)))
                .andExpect(jsonPath("$.data.errors[0].message").value("Student number is unavailable in the selected class"))
                .andExpect(jsonPath("$.data.errors[1].message").value("Student number is unavailable in the selected class"));
        assertThat(score(3, 1)).isNull();
        byte[] fixed = workbook(1, 1, row("rep", 55.25), row("student", "91.25"));
        upload("advisor", CLASS_ONE, false, fixed).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.errors[0].row").value(4));
        assertThat(score(3, 1)).isNull();
        assertThat(score(4, 1)).isEqualByComparingTo("82");
        upload("advisor", CLASS_ONE, true, fixed).andExpect(status().isOk()).andExpect(jsonPath("$.data.saved").value(2));
        upload("admin", CLASS_ONE, false, fixed).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saved").value(0)).andExpect(jsonPath("$.data.unchanged").value(2));
        assertThat(score(4, 1)).isEqualByComparingTo("91.25");
        assertThat(jdbc.queryForObject("SELECT entered_by FROM base_score WHERE student_id = 4 AND period_id = 1",
                Long.class)).isEqualTo(2L);
    }

    @Test
    void refusesMalformedWorkbooksWrongSelectionFormulasDatesAndNumericIdentifiers() throws Exception {
        upload("advisor", CLASS_ONE, true, new byte[]{1, 2, 3}).andExpect(status().isBadRequest());
        upload("advisor", CLASS_ONE, true, workbook(2, 1, row("rep", 55)))
                .andExpect(status().isBadRequest());
        upload("advisor", OTHER_PERIOD, true, workbook(1, 1, row("rep", 55)))
                .andExpect(status().isBadRequest());
        upload("advisor", CLASS_ONE, true, workbook(1, 1, row("rep", ""))).andExpect(status().isBadRequest());
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(workbook(1, 1,
                row("rep", 55), row("student", 2), row(123, 2))));
             var bytes = new ByteArrayOutputStream()) {
            var sheet = workbook.getSheetAt(0);
            var formula = sheet.getRow(2).getCell(1);
            formula.setCellFormula("50+50");
            workbook.getCreationHelper().createFormulaEvaluator().evaluateFormulaCell(formula);
            var dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat((short) 14);
            sheet.getRow(3).getCell(1).setCellStyle(dateStyle);
            workbook.write(bytes);
            upload("advisor", CLASS_ONE, true, bytes.toByteArray()).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.data.errors[*].row", contains(3, 4, 5)));
        }
        assertThat(score(3, 1)).isNull();
    }

    @Test
    void addsDeductionsWithServerActorAndKeepsHistoricalRowsVisible() throws Exception {
        getAs("advisor", DEDUCTIONS + CLASS_ONE).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].categoryName").value("Former discipline"))
                .andExpect(jsonPath("$.data[0].enteredByName").value("Wang Fang"));
        var request = new HashMap<>(deduction(3, 3, "2.75", "  Incident report  "));
        request.put("enteredBy", 2);
        postAs("admin", DEDUCTIONS + OTHER_PERIOD, request).andExpect(status().isOk());
        getAs("advisor", DEDUCTIONS + OTHER_PERIOD).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].studentNumber").value("rep"))
                .andExpect(jsonPath("$.data[0].points").value(2.75))
                .andExpect(jsonPath("$.data[0].reason").value("Incident report"))
                .andExpect(jsonPath("$.data[0].enteredBy").value(1));
        getAs("advisor", DEDUCTIONS + CLASS_ONE).andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void deductionValidatesPointsReasonCategoryStudentAndPeriod() throws Exception {
        for (String points : List.of("0", "-1", "1.001", "10000", "word")) {
            postAs("advisor", DEDUCTIONS + CLASS_ONE, deduction(4, 3, points, "Reason")).andExpect(status().isBadRequest());
        }
        for (String reason : List.of("  ", "\u2003", "\u00a0", "\u202f", "\u2003\t\u00a0", "\u001c", "\u0000")) {
            postAs("advisor", DEDUCTIONS + CLASS_ONE, deduction(4, 3, "1", reason)).andExpect(status().isBadRequest());
        }
        postAs("advisor", DEDUCTIONS + CLASS_ONE, deduction(4, 3, "1", "a".repeat(256))).andExpect(status().isBadRequest());
        for (int category : List.of(1, 2, 4)) {
            postAs("advisor", DEDUCTIONS + CLASS_ONE, deduction(4, category, "1", "Reason")).andExpect(status().isBadRequest());
        }
        postAs("advisor", DEDUCTIONS + CLASS_ONE, deduction(4, 99, "1", "Reason")).andExpect(status().isNotFound());
        postAs("advisor", DEDUCTIONS + CLASS_ONE, deduction(5, 3, "1", "Reason")).andExpect(status().isForbidden());
        postAs("admin", DEDUCTIONS + "?classId=1&periodId=99", deduction(4, 3, "1", "Reason")).andExpect(status().isNotFound());
        getAs("advisor", DEDUCTIONS + CLASS_ONE).andExpect(jsonPath("$.data.length()").value(1));
    }

    private BigDecimal score(int studentId, int periodId) {
        return jdbc.query("SELECT academic_score FROM base_score WHERE student_id = ? AND period_id = ?",
                (row, index) -> row.getBigDecimal(1), studentId, periodId).stream().findFirst().orElse(null);
    }

    private ResultActions upload(String user, String selection, boolean overwrite, byte[] bytes) throws Exception {
        return mockMvc.perform(multipart(SCORES + "/import" + selection + "&overwrite=" + overwrite)
                .file(new MockMultipartFile("file", "scores.xlsx", "application/octet-stream", bytes))
                .header("Authorization", "Bearer " + tokenFor(user)));
    }

    private static Map<String, Object> scores(Object... items) {
        return Map.of("items", List.of(items));
    }

    private static Map<String, Object> item(int studentId, String score) {
        return Map.of("studentId", studentId, "academicScore", score);
    }

    private static Map<String, Object> deduction(int studentId, int categoryId, String points, String reason) {
        return Map.of("studentId", studentId, "categoryId", categoryId, "points", points, "reason", reason);
    }

    private static List<Object> row(Object student, Object score) {
        return List.of(student, score);
    }

    @SafeVarargs
    private static byte[] workbook(int classId, int periodId, List<Object>... data) throws Exception {
        try (var workbook = new XSSFWorkbook(); var bytes = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Base Scores");
            var selection = sheet.createRow(0);
            selection.createCell(0).setCellValue("Class ID");
            selection.createCell(1).setCellValue(Integer.toString(classId));
            selection.createCell(2).setCellValue("Period ID");
            selection.createCell(3).setCellValue(Integer.toString(periodId));
            var headers = sheet.createRow(1);
            headers.createCell(0).setCellValue("Student no.");
            headers.createCell(1).setCellValue("Academic score");
            for (int i = 0; i < data.length; i++) {
                var row = sheet.createRow(i + 2);
                for (int column = 0; column < data[i].size(); column++) {
                    Object value = data[i].get(column);
                    if (value instanceof Number number) row.createCell(column).setCellValue(number.doubleValue());
                    else row.createCell(column).setCellValue(value.toString());
                }
            }
            workbook.write(bytes);
            return bytes.toByteArray();
        }
    }
}
