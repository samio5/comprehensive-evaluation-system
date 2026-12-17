package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Admin management of majors and classes. Test data: major 1 with classes 1 and 2;
 * class 1 has three students (rep, student, disabled), class 2 has one.
 */
class OrgControllerTest extends ApiTestSupport {

    @Test
    void adminListsMajors() throws Exception {
        getAs("admin", "/api/admin/majors")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].name").value("Computer Science and Technology"));
    }

    @Test
    void createAndRenameMajor() throws Exception {
        String response = postAs("admin", "/api/admin/majors", Map.of("name", "Software Engineering"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).path("data").path("id").asLong();

        putAs("admin", "/api/admin/majors/" + id, Map.of("name", "Software Engineering (new)"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Software Engineering (new)"));
    }

    @Test
    void duplicateMajorReturns409() throws Exception {
        postAs("admin", "/api/admin/majors", Map.of("name", "Computer Science and Technology"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void blankMajorNameReturns400() throws Exception {
        postAs("admin", "/api/admin/majors", Map.of("name", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("name")));
    }

    @Test
    void deleteMajorInUseReturns409() throws Exception {
        deleteAs("admin", "/api/admin/majors/1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("classes")));
    }

    @Test
    void studentCannotUseAdminApi() throws Exception {
        getAs("student", "/api/admin/majors")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void listClassesShowsMajorAndCount() throws Exception {
        getAs("admin", "/api/admin/classes")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].name").value("2024 Computer Science 1"))
                .andExpect(jsonPath("$.data[0].majorName").value("Computer Science and Technology"))
                .andExpect(jsonPath("$.data[0].studentCount").value(3));
    }

    @Test
    void createClass() throws Exception {
        postAs("admin", "/api/admin/classes", Map.of("name", "2025 Computer Science 1", "majorId", 1, "gradeYear", 2025))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.majorName").value("Computer Science and Technology"))
                .andExpect(jsonPath("$.data.studentCount").value(0));
    }

    @Test
    void createClassWithUnknownMajorReturns400() throws Exception {
        postAs("admin", "/api/admin/classes", Map.of("name", "Ghost class", "majorId", 99, "gradeYear", 2024))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Major")));
    }

    @Test
    void deleteClassWithStudentsReturns409() throws Exception {
        deleteAs("admin", "/api/admin/classes/1")
                .andExpect(status().isConflict());

        getAs("admin", "/api/admin/classes").andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    void deleteEmptyClass() throws Exception {
        String response = postAs("admin", "/api/admin/classes",
                        Map.of("name", "Empty class", "majorId", 1, "gradeYear", 2024))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).path("data").path("id").asLong();

        deleteAs("admin", "/api/admin/classes/" + id).andExpect(status().isOk());
        getAs("admin", "/api/admin/classes").andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    void deleteUnknownClassReturns404() throws Exception {
        deleteAs("admin", "/api/admin/classes/999").andExpect(status().isNotFound());
    }

    @Test
    void unknownUrlReturns404() throws Exception {
        getAs("admin", "/api/admin/nothing-here")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        deleteAs("admin", "/api/admin/classes/abc").andExpect(status().isBadRequest());
    }
}
