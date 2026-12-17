package com.sam.evaluation.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Base class for API tests: starts the application with the H2 test data and offers small helpers
 * to log in and send authenticated JSON requests. Every test is rolled back afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTestSupport {

    /** Password of every account in the test data. */
    protected static final String PASSWORD = "123456";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    /** Logs in and returns the JWT, or fails the test if the login is refused. */
    protected String tokenFor(String username) throws Exception {
        return tokenFor(username, PASSWORD);
    }

    protected String tokenFor(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(response).path("data").path("token").asText();
        if (token.isEmpty()) {
            throw new AssertionError("Login failed for " + username + ": " + response);
        }
        return token;
    }

    /** Tries to log in and returns the HTTP status (200 on success, 401 on failure). */
    protected int loginStatus(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getStatus();
    }

    protected ResultActions getAs(String username, String url) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", "Bearer " + tokenFor(username)));
    }

    protected ResultActions postAs(String username, String url, Object body) throws Exception {
        return mockMvc.perform(post(url).header("Authorization", "Bearer " + tokenFor(username))
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    protected ResultActions putAs(String username, String url, Object body) throws Exception {
        return mockMvc.perform(put(url).header("Authorization", "Bearer " + tokenFor(username))
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    protected ResultActions deleteAs(String username, String url) throws Exception {
        return mockMvc.perform(delete(url).header("Authorization", "Bearer " + tokenFor(username)));
    }
}
