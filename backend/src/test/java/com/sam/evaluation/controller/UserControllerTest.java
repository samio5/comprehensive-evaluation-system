package com.sam.evaluation.controller;

import com.sam.evaluation.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Admin management of user accounts, roles and advisor-class assignments.
 * Test data: admin(1), advisor(2, classes 1 and 2), rep(3, class 1), student(4, class 1),
 * stu2(5, class 2), disabled(6, class 1, disabled).
 */
class UserControllerTest extends ApiTestSupport {

    @Test
    void listFiltersByRole() throws Exception {
        getAs("admin", "/api/admin/users?role=STUDENT")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)))
                .andExpect(jsonPath("$.data[0].passwordHash").doesNotExist());
    }

    @Test
    void listShowsClassNameAndAdvisorClasses() throws Exception {
        getAs("admin", "/api/admin/users?keyword=advisor")
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].advisorClassIds", hasSize(2)));
        getAs("admin", "/api/admin/users?classId=2")
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].className").value("2024 Computer Science 2"));
    }

    @Test
    void createdStudentCanLogIn() throws Exception {
        postAs("admin", "/api/admin/users", newUser("stu9", "STUDENT", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("stu9"))
                .andExpect(jsonPath("$.data.status").value(1));

        assertThat(loginStatus("stu9", "secret1")).isEqualTo(200);
    }

    @Test
    void createStudentWithoutClassReturns400() throws Exception {
        postAs("admin", "/api/admin/users", newUser("stu9", "STUDENT", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("class")));
    }

    @Test
    void createAdvisorWithClassReturns400() throws Exception {
        postAs("admin", "/api/admin/users", newUser("adv9", "ADVISOR", 1L))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithUnknownClassReturns400() throws Exception {
        postAs("admin", "/api/admin/users", newUser("stu9", "STUDENT", 99L))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shortPasswordReturns400() throws Exception {
        Map<String, Object> body = newUser("stu9", "STUDENT", 1L);
        body.put("password", "123");
        postAs("admin", "/api/admin/users", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("password")));
    }

    @Test
    void duplicateUsernameReturns409() throws Exception {
        postAs("admin", "/api/admin/users", newUser("student", "STUDENT", 1L))
                .andExpect(status().isConflict());
    }

    @Test
    void updateChangesNameRoleAndClass() throws Exception {
        putAs("admin", "/api/admin/users/5", update("Xu Jing", "CLASS_REP", 2L, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("CLASS_REP"))
                .andExpect(jsonPath("$.data.className").value("2024 Computer Science 2"));
    }

    @Test
    void resetPasswordAllowsNewLogin() throws Exception {
        putAs("admin", "/api/admin/users/4/password", Map.of("password", "newpass1"))
                .andExpect(status().isOk());

        assertThat(loginStatus("student", "newpass1")).isEqualTo(200);
        assertThat(loginStatus("student", PASSWORD)).isEqualTo(401);
    }

    @Test
    void disabledUserCannotLogIn() throws Exception {
        putAs("admin", "/api/admin/users/4", update("Zhang Wei", "STUDENT", 1L, 0))
                .andExpect(status().isOk());

        assertThat(loginStatus("student", PASSWORD)).isEqualTo(401);
    }

    @Test
    void adminCannotDisableSelf() throws Exception {
        putAs("admin", "/api/admin/users/1", update("System Administrator", "ADMIN", null, 0))
                .andExpect(status().isConflict());
        putAs("admin", "/api/admin/users/1", update("System Administrator", "ADVISOR", null, 1))
                .andExpect(status().isConflict());
    }

    @Test
    void assignClassesReplacesList() throws Exception {
        putAs("admin", "/api/admin/users/2/classes", Map.of("classIds", List.of(2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.advisorClassIds", hasSize(1)))
                .andExpect(jsonPath("$.data.advisorClassIds[0]").value(2));
    }

    @Test
    void assignUnknownClassReturns400() throws Exception {
        putAs("admin", "/api/admin/users/2/classes", Map.of("classIds", List.of(1, 99)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assignClassesToStudentReturns409() throws Exception {
        putAs("admin", "/api/admin/users/4/classes", Map.of("classIds", List.of(1)))
                .andExpect(status().isConflict());
    }

    @Test
    void changingAdvisorRoleClearsClasses() throws Exception {
        putAs("admin", "/api/admin/users/2", update("Wang Fang", "ADMIN", null, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.advisorClassIds", hasSize(0)));
    }

    @Test
    void unknownUserReturns404() throws Exception {
        putAs("admin", "/api/admin/users/999/password", Map.of("password", "newpass1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void advisorCannotUseAdminApi() throws Exception {
        getAs("advisor", "/api/admin/users").andExpect(status().isForbidden());
        postAs("rep", "/api/admin/users", newUser("x9", "STUDENT", 1L)).andExpect(status().isForbidden());
    }

    private static Map<String, Object> newUser(String username, String role, Long classId) {
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "secret1");
        body.put("realName", "New User");
        body.put("role", role);
        body.put("classId", classId);
        return body;
    }

    private static Map<String, Object> update(String realName, String role, Long classId, int status) {
        Map<String, Object> body = new HashMap<>();
        body.put("realName", realName);
        body.put("role", role);
        body.put("classId", classId);
        body.put("status", status);
        return body;
    }
}
