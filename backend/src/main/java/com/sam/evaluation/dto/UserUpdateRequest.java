package com.sam.evaluation.dto;

import com.sam.evaluation.common.Role;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body for editing a user's name, role, class and enabled status (1 enabled, 0 disabled).
 */
public record UserUpdateRequest(
        @NotBlank @Size(max = 32) String realName,
        @NotNull Role role,
        Long classId,
        @NotNull @Min(0) @Max(1) Integer status) {
}
