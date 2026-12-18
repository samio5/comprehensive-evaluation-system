package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Admin management of periods, categories and rules, and the read-only catalog used by the
 * application form. Test data: active period 1, categories 1 (BASE) and 2 (BONUS, max 10) with
 * rule 1, and application 1 using period 1, category 2 and rule 1.
 */
class CatalogControllerTest extends ApiTestSupport {

    private static Map<String, Object> period(String name, String start, String end) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("startDate", start);
        body.put("endDate", end);
        body.put("scoreMode", "SUM");
        return body;
    }

    private static Map<String, Object> category(String name, String type, double weight, double max) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("type", type);
        body.put("weight", weight);
        body.put("maxPoints", max);
        body.put("sortOrder", 9);
        body.put("enabled", 1);
        return body;
    }

    private long idOf(String response) throws Exception {
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void activatingPeriodDeactivatesOthers() throws Exception {
        String response = postAs("admin", "/api/admin/periods", period("2026-2027 Academic Year", "2026-09-01", "2027-08-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isActive").value(0))
                .andReturn().getResponse().getContentAsString();
        long id = idOf(response);

        putAs("admin", "/api/admin/periods/" + id + "/activate", Map.of()).andExpect(status().isOk());

        getAs("admin", "/api/admin/periods")
                .andExpect(jsonPath("$.data[?(@.isActive == 1)]", hasSize(1)))
                .andExpect(jsonPath("$.data[?(@.isActive == 1)].id").value((int) id));
    }

    @Test
    void periodEndBeforeStartReturns400() throws Exception {
        postAs("admin", "/api/admin/periods", period("Bad period", "2026-09-01", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("end date")));
    }

    @Test
    void deleteUsedPeriodReturns409() throws Exception {
        deleteAs("admin", "/api/admin/periods/1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("in use")));
    }

    @Test
    void createCategoryAndRule() throws Exception {
        String response = postAs("admin", "/api/admin/categories", category("Innovation", "BONUS", 0.1, 15))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long categoryId = idOf(response);

        postAs("admin", "/api/admin/rules", Map.of("categoryId", categoryId, "name", "Patent", "defaultPoints", 8, "enabled", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryId").value((int) categoryId));

        getAs("admin", "/api/admin/rules?categoryId=" + categoryId)
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].name").value("Patent"));
    }

    @Test
    void weightAboveOneReturns400() throws Exception {
        postAs("admin", "/api/admin/categories", category("Too heavy", "BONUS", 1.5, 10))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("weight")));
    }

    @Test
    void ruleAboveCategoryMaxReturns400() throws Exception {
        postAs("admin", "/api/admin/rules", Map.of("categoryId", 2, "name", "Huge", "defaultPoints", 50, "enabled", 1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("maximum")));
    }

    @Test
    void deleteUsedCategoryReturns409() throws Exception {
        deleteAs("admin", "/api/admin/categories/2")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("disable")));
    }

    @Test
    void deleteUnusedRule() throws Exception {
        String response = postAs("admin", "/api/admin/rules", Map.of("categoryId", 2, "name", "Blood donation", "defaultPoints", 2, "enabled", 1))
                .andReturn().getResponse().getContentAsString();
        deleteAs("admin", "/api/admin/rules/" + idOf(response)).andExpect(status().isOk());
    }

    @Test
    void disabledRuleHiddenFromCatalog() throws Exception {
        putAs("admin", "/api/admin/rules/1", Map.of("categoryId", 2, "name", "Major volunteer event", "defaultPoints", 3, "enabled", 0))
                .andExpect(status().isOk());

        getAs("student", "/api/catalog")
                .andExpect(jsonPath("$.data.categories[?(@.id == 2)].rules[*]", hasSize(0)));
    }

    @Test
    void studentCanReadCatalog() throws Exception {
        getAs("student", "/api/catalog")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activePeriod.id").value(1))
                .andExpect(jsonPath("$.data.categories", hasSize(2)))
                .andExpect(jsonPath("$.data.categories[1].rules[0].name").value("Major volunteer event"));
    }

    @Test
    void studentCannotManageCategories() throws Exception {
        postAs("student", "/api/admin/categories", category("Hack", "BONUS", 0.1, 10))
                .andExpect(status().isForbidden());
    }
}
