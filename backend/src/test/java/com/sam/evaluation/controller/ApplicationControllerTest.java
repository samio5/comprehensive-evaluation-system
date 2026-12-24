package com.sam.evaluation.controller;

import com.sam.evaluation.entity.Attachment;
import com.sam.evaluation.entity.ReviewRecord;
import com.sam.evaluation.mapper.AttachmentMapper;
import com.sam.evaluation.mapper.ReviewRecordMapper;
import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The student side of applications. Test data: application 1 belongs to "student" (class 1) and is
 * PENDING_REP; category 2 (BONUS, max 10) has rule 1; "stu2" is in class 2; "rep" is in class 1.
 */
class ApplicationControllerTest extends ApiTestSupport {

    @Autowired
    private AttachmentMapper attachmentMapper;

    @Autowired
    private ReviewRecordMapper reviewRecordMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static Map<String, Object> body(String title, double points) {
        Map<String, Object> body = new HashMap<>();
        body.put("categoryId", 2);
        body.put("ruleId", 1);
        body.put("title", title);
        body.put("description", "Helped at the event.");
        body.put("claimedPoints", points);
        return body;
    }

    private long createDraft(String username, String title) throws Exception {
        String response = postAs(username, "/api/applications", body(title, 3))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void addFakeAttachment(long applicationId) {
        Attachment attachment = new Attachment();
        attachment.setApplicationId(applicationId);
        attachment.setOriginalName("certificate.pdf");
        attachment.setStoredPath("test/certificate.pdf");
        attachment.setFileSize(100L);
        attachment.setContentType("application/pdf");
        attachmentMapper.insert(attachment);
    }

    @Test
    void createDraft() throws Exception {
        postAs("student", "/api/applications", body("Library volunteer", 3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.periodId").value(1))
                .andExpect(jsonPath("$.data.categoryName").value("Volunteer Service"))
                .andExpect(jsonPath("$.data.ruleName").value("Major volunteer event"));

        getAs("student", "/api/applications/mine")
                .andExpect(jsonPath("$.data", hasSize(2)));
        getAs("student", "/api/applications/mine?status=DRAFT")
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].title").value("Library volunteer"));
    }

    @Test
    void pointsAboveCategoryMaxReturns400() throws Exception {
        postAs("student", "/api/applications", body("Too many points", 11))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("maximum")));
    }

    @Test
    void zeroPointsReturns400() throws Exception {
        postAs("student", "/api/applications", body("No points", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("claimedPoints")));
    }

    @Test
    void ruleFromOtherCategoryReturns400() throws Exception {
        Map<String, Object> body = body("Wrong rule", 3);
        body.put("categoryId", 1);
        postAs("student", "/api/applications", body)
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateApplicationReturns409() throws Exception {
        postAs("student", "/api/applications", body("  city MARATHON   volunteer ", 3))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already")));
    }

    @Test
    void editPendingApplicationReturns409() throws Exception {
        Map<String, Object> body = body("Changed title", 3);
        body.put("version", 0);
        putAs("student", "/api/applications/1", body)
                .andExpect(status().isConflict());
    }

    @Test
    void editDraft() throws Exception {
        long id = createDraft("student", "Library volunteer");
        Map<String, Object> body = body("Library volunteer (40 hours)", 4);
        body.put("version", 0);
        putAs("student", "/api/applications/" + id, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Library volunteer (40 hours)"))
                .andExpect(jsonPath("$.data.version").value(1));
    }

    @Test
    void staleVersionReturns409() throws Exception {
        long id = createDraft("student", "Library volunteer");
        Map<String, Object> first = body("First save", 3);
        first.put("version", 0);
        putAs("student", "/api/applications/" + id, first).andExpect(status().isOk());

        Map<String, Object> second = body("Second save from an old tab", 3);
        second.put("version", 0);
        putAs("student", "/api/applications/" + id, second)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("reload")));
    }

    @Test
    void otherStudentCannotEdit() throws Exception {
        long id = createDraft("student", "Library volunteer");
        Map<String, Object> body = body("Hijacked", 3);
        body.put("version", 0);
        putAs("stu2", "/api/applications/" + id, body).andExpect(status().isForbidden());
    }

    @Test
    void submitWithoutFileReturns400() throws Exception {
        long id = createDraft("student", "Library volunteer");
        postAs("student", "/api/applications/" + id + "/submit", Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("proof file")));
    }

    @Test
    void submitWritesReviewRecord() throws Exception {
        long id = createDraft("student", "Library volunteer");
        addFakeAttachment(id);

        postAs("student", "/api/applications/" + id + "/submit", Map.of())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_REP"));

        List<ReviewRecord> records = reviewRecordMapper.listChronological(id);
        assertThat(records).hasSize(1);
        assertThat(records.get(0).getAction()).isEqualTo("SUBMIT");
        assertThat(records.get(0).getTier()).isZero();

        postAs("student", "/api/applications/" + id + "/submit", Map.of())
                .andExpect(status().isConflict());
    }

    @Test
    void resubmitReturnedApplication() throws Exception {
        jdbcTemplate.update("UPDATE bonus_application SET status = 'RETURNED' WHERE id = 1");
        addFakeAttachment(1);

        Map<String, Object> body = body("City marathon volunteer", 3);
        body.put("description", "Added the volunteer certificate.");
        body.put("version", 0);
        putAs("student", "/api/applications/1", body).andExpect(status().isOk());

        postAs("student", "/api/applications/1/submit", Map.of())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_REP"));
    }

    @Test
    void deleteDraftOnly() throws Exception {
        long id = createDraft("student", "Library volunteer");
        addFakeAttachment(id);
        deleteAs("student", "/api/applications/" + id).andExpect(status().isOk());
        getAs("student", "/api/applications/" + id).andExpect(status().isNotFound());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM attachment WHERE application_id = ?", Integer.class, id)).isZero();

        deleteAs("student", "/api/applications/1").andExpect(status().isConflict());
    }

    @Test
    void refusesToDeleteDraftWithRecordedHistory() throws Exception {
        long id = createDraft("student", "Library volunteer");
        addFakeAttachment(id);
        postAs("student", "/api/applications/" + id + "/submit", Map.of()).andExpect(status().isOk());

        // Even if a legacy application's status was reset, the audit record protects it.
        jdbcTemplate.update("UPDATE bonus_application SET status = 'DRAFT' WHERE id = ?", id);
        deleteAs("student", "/api/applications/" + id).andExpect(status().isConflict());
        getAs("student", "/api/applications/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviews", hasSize(1)))
                .andExpect(jsonPath("$.data.attachments", hasSize(1)));
    }

    @Test
    void ordersByTimestampThenIdAndDistinguishesLegacyNamesFromRecordedNames() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO review_record
                    (id, application_id, reviewer_id, reviewer_name, tier, action,
                     from_status, to_status, comment, created_at)
                VALUES (101, 1, 3, 'Zhou Min', 1, 'RETURN',
                        'PENDING_REP', 'RETURNED', 'Add proof', '2026-01-01 10:00:01'),
                       (100, 1, 4, NULL, 0, 'SUBMIT',
                        'DRAFT', 'PENDING_REP', NULL, '2026-01-01 10:00:01'),
                       (102, 1, 3, NULL, 1, 'RETURN',
                        'PENDING_REP', 'RETURNED', 'Earlier request', '2026-01-01 10:00:00')
                """);
        putAs("admin", "/api/admin/users/3", Map.of(
                "realName", "Min Zhou", "role", "CLASS_REP", "classId", 1, "status", 1))
                .andExpect(status().isOk());

        getAs("student", "/api/applications/1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviews", hasSize(3)))
                .andExpect(jsonPath("$.data.reviews[0].id").value(102))
                .andExpect(jsonPath("$.data.reviews[1].id").value(100))
                .andExpect(jsonPath("$.data.reviews[2].id").value(101))
                .andExpect(jsonPath("$.data.reviews[0].reviewerId").value(3))
                .andExpect(jsonPath("$.data.reviews[0].reviewerName").value("Min Zhou"))
                .andExpect(jsonPath("$.data.reviews[0].reviewerNameRecorded").value(false))
                .andExpect(jsonPath("$.data.reviews[2].reviewerId").value(3))
                .andExpect(jsonPath("$.data.reviews[2].reviewerName").value("Zhou Min"))
                .andExpect(jsonPath("$.data.reviews[2].reviewerNameRecorded").value(true))
                .andExpect(jsonPath("$.data.reviews[2].comment").value("Add proof"))
                .andExpect(jsonPath("$.data.reviews[2].createdAt").isNotEmpty());
    }

    @Test
    void detailShowsAttachmentsAndHistory() throws Exception {
        long id = createDraft("student", "Library volunteer");
        addFakeAttachment(id);
        postAs("student", "/api/applications/" + id + "/submit", Map.of()).andExpect(status().isOk());

        getAs("student", "/api/applications/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentName").value("Zhang Wei"))
                .andExpect(jsonPath("$.data.className").value("2024 Computer Science 1"))
                .andExpect(jsonPath("$.data.categoryMaxPoints").value(10))
                .andExpect(jsonPath("$.data.attachments", hasSize(1)))
                .andExpect(jsonPath("$.data.attachments[0].storedPath").doesNotExist())
                .andExpect(jsonPath("$.data.reviews", hasSize(1)))
                .andExpect(jsonPath("$.data.reviews[0].reviewerId").value(4))
                .andExpect(jsonPath("$.data.reviews[0].reviewerName").value("Zhang Wei"))
                .andExpect(jsonPath("$.data.reviews[0].reviewerNameRecorded").value(true));
    }

    @Test
    void studentCannotSeeOthersApplication() throws Exception {
        getAs("stu2", "/api/applications/1").andExpect(status().isForbidden());
    }

    @Test
    void repSeesOwnClassOnly() throws Exception {
        getAs("rep", "/api/applications/1").andExpect(status().isOk());

        long other = createDraft("stu2", "Class 2 volunteer");
        jdbcTemplate.update("UPDATE bonus_application SET status = 'PENDING_REP' WHERE id = ?", other);
        getAs("rep", "/api/applications/" + other).andExpect(status().isForbidden());
    }

    @Test
    void advisorAndAdminSeeAssignedApplications() throws Exception {
        jdbcTemplate.update("UPDATE bonus_application SET status = 'PENDING_ADVISOR' WHERE id = 1");
        getAs("advisor", "/api/applications/1").andExpect(status().isOk());
        getAs("admin", "/api/applications/1").andExpect(status().isOk());
    }

    @Test
    void advisorWithoutClassCannotSeeApplication() throws Exception {
        jdbcTemplate.update("DELETE FROM advisor_class WHERE advisor_id = 2 AND class_id = 1");
        jdbcTemplate.update("UPDATE bonus_application SET status = 'PENDING_ADVISOR' WHERE id = 1");
        getAs("advisor", "/api/applications/1").andExpect(status().isForbidden());
    }

    @Test
    void advisorCannotCreateApplication() throws Exception {
        postAs("advisor", "/api/applications", body("Not a student", 3))
                .andExpect(status().isForbidden());
    }

    @Test
    void noActivePeriodReturns409() throws Exception {
        jdbcTemplate.update("UPDATE eval_period SET is_active = 0");
        postAs("student", "/api/applications", body("Library volunteer", 3))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("active")));
    }
}
