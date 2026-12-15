package com.sam.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sam.evaluation.common.Role;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * A user account of any role. Maps to table {@code sys_user}.
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt hash, never the plain password. */
    private String passwordHash;

    private String realName;

    private Role role;

    /** Class of a student or class rep; null for advisors and admins. */
    private Long classId;

    /** 1 = enabled, 0 = disabled. */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
