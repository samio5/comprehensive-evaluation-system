package com.sam.evaluation.security;

import com.sam.evaluation.common.Role;

/**
 * The logged-in user, stored in the Spring Security context for the duration of one request.
 *
 * @param classId class of a student or class rep; null for advisors and admins
 */
public record LoginUser(Long id, String username, Role role, Long classId) {
}
