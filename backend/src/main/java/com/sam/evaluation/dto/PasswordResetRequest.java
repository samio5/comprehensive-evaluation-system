package com.sam.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body for an administrator resetting a user's password.
 */
public record PasswordResetRequest(@NotBlank @Size(min = 6, max = 64) String password) {
}
