package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.LoginRequest;
import com.sam.evaluation.dto.LoginResponse;
import com.sam.evaluation.dto.UserInfo;
import com.sam.evaluation.entity.SysUser;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.JwtUtil;
import com.sam.evaluation.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Login and current-user lookup.
 */
@Service
public class AuthService {

    /** Same message for every login failure, so it does not reveal which usernames exist. */
    private static final String LOGIN_FAILED = "Wrong username or password";

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(SysUserMapper sysUserMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /**
     * Checks the username and password and returns a new token.
     *
     * @throws BusinessException 401 if the user does not exist, is disabled or the password is wrong
     */
    public LoginResponse login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.username()));
        if (user == null || user.getStatus() != 1
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized(LOGIN_FAILED);
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new LoginResponse(token, UserInfo.from(user));
    }

    /** Returns the details of the user who sent the current request. */
    public UserInfo currentUserInfo() {
        SysUser user = sysUserMapper.selectById(SecurityUtils.currentUser().id());
        if (user == null) {
            throw BusinessException.unauthorized("Not logged in");
        }
        return UserInfo.from(user);
    }
}
