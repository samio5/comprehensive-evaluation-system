package com.sam.evaluation.dto;

import com.sam.evaluation.common.Role;

import java.util.List;

/**
 * A user as shown in the admin user list. Never contains the password hash.
 *
 * @param className       name of the user's class, or null
 * @param advisorClassIds classes assigned to an advisor; empty for other roles
 */
public record UserView(Long id, String username, String realName, Role role, Long classId,
                       String className, Integer status, List<Long> advisorClassIds) {
}
