package com.sam.evaluation.dto;

import com.sam.evaluation.common.Role;
import com.sam.evaluation.entity.SysUser;

/**
 * Public view of a user. Never contains the password hash.
 */
public record UserInfo(Long id, String username, String realName, Role role, Long classId) {

    public static UserInfo from(SysUser user) {
        return new UserInfo(user.getId(), user.getUsername(), user.getRealName(), user.getRole(), user.getClassId());
    }
}
