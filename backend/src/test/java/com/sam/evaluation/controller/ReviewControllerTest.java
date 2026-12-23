package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReviewControllerTest extends ApiTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void scopesQueuesAndDirectReadsByTierAndClass() throws Exception {
        getAs("student", "/api/review").andExpect(status().isForbidden());
        getAs("admin", "/api/review").andExpect(status().isForbidden());
        getAs("rep", "/api/review").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applications[0].id").value(1));
        getAs("rep", "/api/review?classId=2").andExpect(status().isForbidden());
        getAs("advisor", "/api/applications/1").andExpect(status().isForbidden());
        getAs("advisor", "/api/review").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.classes", hasSize(2)))
                .andExpect(jsonPath("$.data.applications", hasSize(0)));

        decide("rep", "APPROVE", 0, Map.of("comment", "Proof checked")).andExpect(status().isOk());
        getAs("rep", "/api/applications/1").andExpect(status().isForbidden());
        getAs("advisor", "/api/applications/1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviews[0].comment").value("Proof checked"));
        getAs("advisor", "/api/review?classId=2").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applications", hasSize(0)));
        getAs("advisor", "/api/review?classId=3").andExpect(status().isForbidden());
    }

    @Test
    void selfReviewStaysPendingUntilAnotherSameClassRepIsAssigned() throws Exception {
        jdbc.update("UPDATE bonus_application SET student_id = 3 WHERE id = 1");
        getAs("rep", "/api/review").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applications", hasSize(0)));
        decide("rep", "APPROVE", 0, Map.of()).andExpect(status().isForbidden());
        decide("advisor", "CONFIRM", 0, Map.of()).andExpect(status().isConflict());
        decide("admin", "APPROVE", 0, Map.of()).andExpect(status().isForbidden());
        getAs("rep", "/api/applications/1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_REP"))
                .andExpect(jsonPath("$.data.reviews", hasSize(0)));

        putAs("admin", "/api/admin/users/4", Map.of(
                "realName", "Zhang Wei", "role", "CLASS_REP", "classId", 1, "status", 1))
                .andExpect(status().isOk());
        decide("student", "APPROVE", 0, Map.of()).andExpect(status().isOk());
    }

    @Test
    void requiresCommentsForReturnAndRejectAtEachTier() throws Exception {
        for (String action : List.of("RETURN", "REJECT")) {
            decide("rep", action, 0, Map.of("comment", " \t ")).andExpect(status().isBadRequest());
        }
        decide("rep", "APPROVE", 0, Map.of()).andExpect(status().isOk());
        for (String action : List.of("RETURN", "REJECT")) {
            decide("advisor", action, 1, Map.of()).andExpect(status().isBadRequest());
        }
        decide("advisor", "REJECT", 1, Map.of("comment", "Proof could not be verified"))
                .andExpect(status().isOk());
        getAs("student", "/api/applications/1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.reviews[1].tier").value(2));
    }

    @Test
    void validatesFinalPointsAndPreservesWinningDecision() throws Exception {
        decide("rep", "CONFIRM", 0, Map.of()).andExpect(status().isConflict());
        decide("rep", "APPROVE", 0, Map.of()).andExpect(status().isOk());
        decide("rep", "REJECT", 0, Map.of("comment", "Too late")).andExpect(status().isConflict());
        for (String value : List.of("-0.01", "2.345", "10000", "10.01")) {
            decide("advisor", "CONFIRM", 1, Map.of("finalPoints", new BigDecimal(value)))
                    .andExpect(status().isBadRequest());
        }
        decide("advisor", "CONFIRM", 1, Map.of("finalPoints", "4.25")).andExpect(status().isOk());
        decide("advisor", "CONFIRM", 1, Map.of("finalPoints", "2.00")).andExpect(status().isConflict());
        getAs("student", "/api/applications/1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.finalPoints").value(4.25))
                .andExpect(jsonPath("$.data.reviews", hasSize(2)))
                .andExpect(jsonPath("$.data.reviews[1].fromStatus").value("PENDING_ADVISOR"));
    }

    @Test
    void batchUsesDefaultsAndReportsInvalidItem() throws Exception {
        decide("rep", "APPROVE", 0, Map.of()).andExpect(status().isOk());
        var item = Map.of("applicationId", 1, "version", 1);
        postAs("rep", "/api/review/batch-confirm", Map.of("items", List.of(item)))
                .andExpect(status().isForbidden());
        postAs("advisor", "/api/review/batch-confirm", Map.of("items", List.of(
                item, Map.of("applicationId", 99, "version", 0, "finalPoints", "1.111"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("items[1]")));
        postAs("advisor", "/api/review/batch-confirm", Map.of("items", List.of(
                item, Map.of("applicationId", 99, "version", 0, "finalPoints", "NaN"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("Batch item 2")));
        jdbc.update("UPDATE eval_category SET max_points = 2.50 WHERE id = 2");
        postAs("advisor", "/api/review/batch-confirm", Map.of("items", List.of(item)))
                .andExpect(status().isOk());
        getAs("student", "/api/applications/1").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.finalPoints").value(2.50));
    }

    private ResultActions decide(String username, String action, int version, Map<String, ?> fields) throws Exception {
        var request = new HashMap<String, Object>(fields);
        request.put("action", action);
        request.put("version", version);
        return postAs(username, "/api/review/1/decision", request);
    }
}
