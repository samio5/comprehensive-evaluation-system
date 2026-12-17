package com.sam.evaluation.dto;

import com.sam.evaluation.common.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body for creating a user. {@code classId} is required for students and class representatives
 * and must be empty for advisors and administrators.
 */
public record UserCreateRequest(
        @NotBlank @Size(min = 3, max = 32)
        @Pattern(regexp = "[A-Za-z0-9_]+", message = "may contain only letters, digits and _")
        String username,
        @NotBlank @Size(min = 6, max = 64) String password,
        @NotBlank @Size(max = 32) String realName,
        @NotNull Role role,
        Long classId) {
}
