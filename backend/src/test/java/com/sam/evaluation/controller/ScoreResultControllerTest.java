package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ScoreResultControllerTest extends ApiTestSupport {
    private static final String API = "/api/score-results";
    private static final String MINE = API + "/mine?periodId=";
    private static final String STUDENT = API + "/students/4?periodId=";
    private static final String RANKINGS = API + "/rankings?periodId=1";
    private static final String REBUILD = API + "/recalculate";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void calculatesSeedExamplesFromApprovedFinalPointsAndPersistsOneSnapshotPerStudent() throws Exception {
        fixtureRoster();
        approvedBonus(1, "3.00");
        addDeduction(7, 1, "5.00");
        jdbc.update("UPDATE bonus_application SET final_points = 99 WHERE id = 1");
        getAs("student", MINE + 1).andExpect(status().isOk()).andExpect(jsonPath("$.data").doesNotExist());

        publishMajor("admin", 1);
        getAs("student", MINE + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.baseScore").value(82))
                .andExpect(jsonPath("$.data.bonusScore").value(3))
                .andExpect(jsonPath("$.data.totalScore").value(85))
                .andExpect(jsonPath("$.data.majorRank").doesNotExist());
        getAs("admin", API + "/students/7?periodId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalScore").value(74))
                .andExpect(jsonPath("$.data.items[1].points").value(5));

        publishMajor("admin", 1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM score_summary", Integer.class)).isEqualTo(5);
    }

    @Test
    void weightsBeforeRoundingAndSubtractsCappedDeductionsEvenWithZeroDeductionWeight() throws Exception {
        fixtureRoster();
        period(2, "WEIGHTED");
        approvedBonus(2, "3.25");
        addDeduction(4, 2, "20.00");
        addDeduction(4, 2, "20.00");
        jdbc.update("INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES (4, 2, 82.02, 2)");

        calculate("advisor", 1);
        calculate("advisor", 2);
        getAs("student", MINE + 1).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalScore").value(82));
        getAs("student", MINE + 2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scoreMode").value("WEIGHTED"))
                .andExpect(jsonPath("$.data.items[0].contribution").value(49.212))
                .andExpect(jsonPath("$.data.items[0].rawPoints").doesNotExist())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(3.25))
                .andExpect(jsonPath("$.data.items[1].points").value(3.25))
                .andExpect(jsonPath("$.data.items[1].contribution").value(0.325))
                .andExpect(jsonPath("$.data.items[2].rawPoints").doesNotExist())
                .andExpect(jsonPath("$.data.deductionScore").value(30))
                .andExpect(jsonPath("$.data.totalScore").value(19.54));
        getAs("rep", MINE + 2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.baseScore").value(0))
                .andExpect(jsonPath("$.data.totalScore").value(0));
    }

    @Test
    void keepsCappedCategoryItemsAndTotalsAtTheSamePublishedRevision() throws Exception {
        fixtureRoster();
        approvedBonus(1, "9.25");
        approvedBonus(1, "3.19");
        addDeduction(4, 1, "31.00");
        calculate("admin", 1);
        jdbc.update("UPDATE base_score SET academic_score = 81.73 WHERE student_id = 4");
        jdbc.update("UPDATE eval_category SET max_points = 8 WHERE id = 2");
        getAs("admin", STUDENT + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(12.44))
                .andExpect(jsonPath("$.data.items[1].points").value(10))
                .andExpect(jsonPath("$.data.totalScore").value(62));
        calculate("advisor", 1);
        getAs("admin", STUDENT + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(12.44))
                .andExpect(jsonPath("$.data.items[1].points").value(8))
                .andExpect(jsonPath("$.data.totalScore").value(59.73));
    }

    @Test
    void publishesOnlyApprovedFinalPointsAndDistinguishesZeroFromUnavailable() throws Exception {
        fixtureRoster();
        period(2, "SUM");
        approvedBonus(1, "6.00");
        approvedBonus(1, "4.00");
        calculate("advisor", 1);
        getAs("student", MINE + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(10))
                .andExpect(jsonPath("$.data.items[1].points").value(10));

        approvedBonus(1, "3.00");
        approvedBonus(2, "0.00");
        jdbc.update("""
                INSERT INTO bonus_application (student_id, period_id, category_id, rule_id, title,
                    claimed_points, final_points, status, version)
                VALUES (4, 1, 2, 1, 'Pending advisor', 9, 7, 'PENDING_ADVISOR', 2),
                       (4, 1, 2, 1, 'Returned', 9, 7, 'RETURNED', 2),
                       (4, 1, 2, 1, 'Rejected', 9, 7, 'REJECTED', 2),
                       (3, 1, 2, 1, 'Another student', 9, 7.25, 'APPROVED', 2)
                """);
        calculate("advisor", 1);
        calculate("advisor", 2);
        getAs("student", MINE + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(13))
                .andExpect(jsonPath("$.data.items[1].points").value(10));
        getAs("rep", MINE + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(7.25))
                .andExpect(jsonPath("$.data.items[1].points").value(7.25));
        getAs("student", MINE + 2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(0))
                .andExpect(jsonPath("$.data.items[1].points").value(0));
    }

    @Test
    void keepsLegacySnapshotsReadableUntilRecalculationPublishesBothValues() throws Exception {
        fixtureRoster();
        approvedBonus(1, "9.00");
        approvedBonus(1, "4.00");
        calculate("admin", 1);
        jdbc.update("UPDATE score_summary SET breakdown_json = ? WHERE student_id = 4 AND period_id = 1", """
                [{"name":"Academic score","type":"BASE","points":82,"weight":null,"contribution":82},
                 {"name":"Volunteer Service","type":"BONUS","points":10,"weight":null,"contribution":10}]
                """);
        Map<String, Object> legacy = storedSummary(4, 1);
        Map<String, Object> cap = Map.of("name", "Volunteer Service", "type", "BONUS", "weight", 0.1,
                "maxPoints", 7.23, "sortOrder", 2, "enabled", 1);
        String category = "/api/admin/categories/2";
        putAs("advisor", category, cap).andExpect(status().isForbidden());
        var invalidCap = new HashMap<>(cap);
        invalidCap.put("maxPoints", 7.234);
        putAs("admin", category, invalidCap).andExpect(status().isBadRequest());
        putAs("admin", category, cap).andExpect(status().isOk());
        approvedBonus(1, "2.00");

        getAs("student", MINE + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").doesNotExist())
                .andExpect(jsonPath("$.data.items[1].points").value(10))
                .andExpect(jsonPath("$.data.totalScore").value(92));
        assertThat(storedSummary(4, 1)).isEqualTo(legacy);

        calculate("advisor", 1);
        getAs("student", MINE + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(15))
                .andExpect(jsonPath("$.data.items[1].points").value(7.23))
                .andExpect(jsonPath("$.data.totalScore").value(89.23));
    }

    @Test
    void ranksTiesBeforeFilteringAdvisorRowsAndChecksAllAccessPaths() throws Exception {
        fixtureRoster();
        approvedBonus(1, "3.00");
        addDeduction(7, 1, "5.00");
        publishMajor("admin", 1);
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        calculate("advisor", 1);

        getAs("student", RANKINGS + "&classId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].ranking").value(contains(1, 2, 2, 4)));
        getAs("advisor", RANKINGS + "&majorId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].ranking").value(contains(1, 3, 3, 5)))
                .andExpect(jsonPath("$.data[?(@.studentId == 5)]").isEmpty());
        getAs("admin", RANKINGS + "&majorId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].ranking").value(contains(1, 2, 3, 3, 5)));
        getAs("advisor", API + "/options").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.classes[*].id").value(contains(1)));
        getAs("student", RANKINGS + "&classId=2").andExpect(status().isForbidden());
        getAs("rep", RANKINGS + "&majorId=1").andExpect(status().isForbidden());
        getAs("advisor", RANKINGS + "&classId=2").andExpect(status().isForbidden());
        getAs("advisor", RANKINGS + "&majorId=90").andExpect(status().isForbidden());
        getAs("rep", STUDENT + 1).andExpect(status().isForbidden());
        getAs("advisor", API + "/students/5?periodId=1").andExpect(status().isForbidden());
        postAs("student", REBUILD, Map.of()).andExpect(status().isForbidden());
        postAs("advisor", REBUILD, Map.of("periodId", 1, "classId", 2)).andExpect(status().isForbidden());
        postAs("advisor", REBUILD, Map.of("periodId", 1, "majorId", 90)).andExpect(status().isForbidden());
        postAs("advisor", REBUILD, Map.of("periodId", 1, "classId", 1, "majorId", 1)).andExpect(status().isBadRequest());
    }

    @Test
    void onDemandPublishesOnlyTheSelectedClassOrAssignedClassesInTheMajor() throws Exception {
        fixtureRoster();
        publishMajor("admin", 1);
        Map<String, Object> otherClass = storedSummary(5, 1);
        jdbc.update("UPDATE base_score SET academic_score = 10 WHERE student_id = 5");
        jdbc.update("UPDATE base_score SET academic_score = 95 WHERE student_id = 4");

        calculate("advisor", 1);
        assertThat(storedSummary(5, 1)).isEqualTo(otherClass);
        getAs("admin", API + "/students/5?periodId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalScore").value(90))
                .andExpect(jsonPath("$.data.majorRank").value(3));
        getAs("student", MINE + 1).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalScore").value(95));

        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        jdbc.update("UPDATE base_score SET academic_score = 96 WHERE student_id = 4");
        publishMajor("advisor", 1);
        assertThat(storedSummary(5, 1)).isEqualTo(otherClass);
        getAs("student", MINE + 1).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalScore").value(96));
    }

    @Test
    void waitsForAllClassesToPublishComparableScoresBeforeShowingMajorRanks() throws Exception {
        fixtureRoster();
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        calculate("advisor", 1);
        getAs("admin", API + "/students/5?periodId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());
        getAs("advisor", STUDENT + 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.majorRank").doesNotExist());
        getAs("advisor", RANKINGS + "&majorId=1").andExpect(status().isConflict());
        getAs("advisor", RANKINGS + "&classId=1").andExpect(status().isOk());

        publishMajor("admin", 1);
        getAs("advisor", RANKINGS + "&majorId=1").andExpect(status().isOk());
        jdbc.update("UPDATE eval_period SET score_mode = 'WEIGHTED' WHERE id = 1");
        publishMajor("advisor", 1);
        getAs("advisor", RANKINGS + "&majorId=1").andExpect(status().isConflict());
        publishMajor("admin", 1);
        getAs("advisor", RANKINGS + "&majorId=1").andExpect(status().isOk());
    }

    @Test
    void finalConfirmationPublishesTheApplicationsOwnPeriodAndUpdatesPeerRanks() throws Exception {
        fixtureRoster();
        period(2, "SUM");
        jdbc.update("UPDATE bonus_application SET period_id = 2, status = 'PENDING_ADVISOR' WHERE id = 1");
        jdbc.update("INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES (3, 2, 1, 2)");
        calculate("advisor", 1);
        publishMajor("admin", 2);
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        Map<String, Object> otherClass = storedSummary(5, 2);
        jdbc.update("""
                INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES (5, 2, 95, 2)
                """);
        jdbc.update("UPDATE base_score SET academic_score = 99 WHERE student_id = 3 AND period_id = 2");
        postAs("advisor", "/api/review/1/decision", Map.of("action", "CONFIRM", "version", 0, "finalPoints", 2.35))
                .andExpect(status().isOk());
        assertThat(storedSummary(5, 2)).isEqualTo(otherClass);
        getAs("student", MINE + 2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[1].rawPoints").value(2.35))
                .andExpect(jsonPath("$.data.totalScore").value(2.35)).andExpect(jsonPath("$.data.classRank").value(1));
        getAs("rep", MINE + 2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalScore").value(1)).andExpect(jsonPath("$.data.classRank").value(2));
        getAs("student", MINE + 1).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalScore").value(82));
        assertThat(jdbc.queryForObject(
                "SELECT class_rank FROM score_summary WHERE student_id = 3 AND period_id = 2", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void batchConfirmationPublishesOnlyTheApplicantsInEachPeriod() throws Exception {
        fixtureRoster();
        period(2, "SUM");
        jdbc.update("UPDATE bonus_application SET status = 'PENDING_ADVISOR' WHERE id = 1");
        jdbc.update("""
                INSERT INTO bonus_application (id, student_id, period_id, category_id, rule_id, title,
                    claimed_points, status, version)
                VALUES (2, 7, 2, 2, 1, 'Earlier period review', 3, 'PENDING_ADVISOR', 0)
                """);
        publishMajor("admin", 1);
        publishMajor("admin", 2);
        jdbc.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 2");
        Map<String, Object> outsideFirst = storedSummary(5, 1);
        Map<String, Object> outsideSecond = storedSummary(5, 2);
        jdbc.update("UPDATE base_score SET academic_score = 20 WHERE student_id = 5 AND period_id = 1");
        jdbc.update("INSERT INTO base_score (student_id, period_id, academic_score, entered_by) VALUES (5, 2, 65, 2)");
        jdbc.update("UPDATE base_score SET academic_score = 99 WHERE student_id = 7 AND period_id = 1");

        postAs("advisor", "/api/review/batch-confirm", Map.of("items", List.of(
                Map.of("applicationId", 1, "version", 0), Map.of("applicationId", 2, "version", 0))))
                .andExpect(status().isOk());
        assertThat(storedSummary(5, 1)).isEqualTo(outsideFirst);
        assertThat(storedSummary(5, 2)).isEqualTo(outsideSecond);
        getAs("student", MINE + 1).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalScore").value(85));
        getAs("admin", API + "/students/7?periodId=2").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalScore").value(3));
        getAs("admin", API + "/students/7?periodId=1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalScore").value(79));
    }

    private void fixtureRoster() {
        jdbc.update("""
                INSERT INTO sys_user (id, username, password_hash, real_name, role, class_id)
                SELECT 7, 'fourth', password_hash, 'Fourth Student', 'STUDENT', 1 FROM sys_user WHERE id = 4
                """);
        jdbc.update("""
                INSERT INTO base_score (student_id, period_id, academic_score, entered_by)
                VALUES (3, 1, 98, 2), (4, 1, 82, 2), (5, 1, 90, 2), (6, 1, 85, 2), (7, 1, 79, 2)
                """);
        jdbc.update("""
                INSERT INTO eval_category (id, name, type, weight, max_points, sort_order)
                VALUES (3, 'Deduction', 'DEDUCTION', 0.00, 30, 3)
                """);
    }

    private void period(int id, String mode) {
        jdbc.update("""
                INSERT INTO eval_period (id, name, start_date, end_date, is_active, score_mode)
                VALUES (?, 'Earlier year', '2024-09-01', '2025-08-31', 0, ?)
                """, id, mode);
    }

    private void approvedBonus(int periodId, String points) {
        jdbc.update("""
                INSERT INTO bonus_application (student_id, period_id, category_id, rule_id, title,
                    claimed_points, final_points, status, version)
                VALUES (4, ?, 2, 1, 'Approved fixture', 9, ?, 'APPROVED', 2)
                """, periodId, new BigDecimal(points));
    }

    private void addDeduction(int studentId, int periodId, String points) {
        jdbc.update("""
                INSERT INTO deduction_record (student_id, period_id, category_id, points, reason, entered_by)
                VALUES (?, ?, 3, ?, 'Test reason', 2)
                """, studentId, periodId, new BigDecimal(points));
    }

    private void calculate(String actor, int periodId) throws Exception {
        postAs(actor, REBUILD, Map.of("periodId", periodId, "classId", 1)).andExpect(status().isOk());
    }

    private void publishMajor(String actor, int periodId) throws Exception {
        postAs(actor, REBUILD, Map.of("periodId", periodId, "majorId", 1)).andExpect(status().isOk());
    }

    private Map<String, Object> storedSummary(int studentId, int periodId) {
        return jdbc.queryForMap("SELECT * FROM score_summary WHERE student_id = ? AND period_id = ?", studentId, periodId);
    }
}
