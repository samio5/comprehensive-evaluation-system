package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.AdvisorClassesRequest;
import com.sam.evaluation.dto.UserCreateRequest;
import com.sam.evaluation.dto.UserUpdateRequest;
import com.sam.evaluation.dto.UserView;
import com.sam.evaluation.entity.AdvisorClass;
import com.sam.evaluation.entity.Clazz;
import com.sam.evaluation.entity.SysUser;
import com.sam.evaluation.mapper.AdvisorClassMapper;
import com.sam.evaluation.mapper.ClazzMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * User accounts, role changes, password resets and advisor-class assignments (admin only).
 */
@Service
public class UserService {

    private final SysUserMapper sysUserMapper;
    private final ClazzMapper clazzMapper;
    private final AdvisorClassMapper advisorClassMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(SysUserMapper sysUserMapper, ClazzMapper clazzMapper,
                       AdvisorClassMapper advisorClassMapper, PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.clazzMapper = clazzMapper;
        this.advisorClassMapper = advisorClassMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Lists users, optionally filtered by role, class and a keyword that matches the username or
     * real name.
     */
    public List<UserView> list(Role role, Long classId, String keyword) {
        LambdaQueryWrapper<SysUser> query = new LambdaQueryWrapper<SysUser>()
                .eq(role != null, SysUser::getRole, role)
                .eq(classId != null, SysUser::getClassId, classId)
                .and(StringUtils.hasText(keyword), q -> q
                        .like(SysUser::getUsername, keyword)
                        .or()
                        .like(SysUser::getRealName, keyword))
                .orderByAsc(SysUser::getId);
        List<SysUser> users = sysUserMapper.selectList(query);

        Map<Long, String> classNames = clazzMapper.selectList(null).stream()
                .collect(Collectors.toMap(Clazz::getId, Clazz::getName));
        Map<Long, List<Long>> advisorClasses = advisorClassMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(AdvisorClass::getAdvisorId,
                        Collectors.mapping(AdvisorClass::getClassId, Collectors.toList())));

        return users.stream()
                .map(u -> toView(u, classNames.get(u.getClassId()), advisorClasses.getOrDefault(u.getId(), List.of())))
                .toList();
    }

    public UserView create(UserCreateRequest request) {
        checkClassRule(request.role(), request.classId());
        Long sameName = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.username()));
        if (sameName > 0) {
            throw BusinessException.conflict("Username is already taken");
        }
        SysUser user = new SysUser();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName().trim());
        user.setRole(request.role());
        user.setClassId(request.classId());
        user.setStatus(1);
        sysUserMapper.insert(user);
        return view(user.getId());
    }

    /**
     * Changes a user's name, role, class and status. When an advisor gets another role, their
     * class assignments are removed.
     *
     * @throws BusinessException 409 if an admin tries to disable or demote their own account
     */
    @Transactional
    public UserView update(Long id, UserUpdateRequest request) {
        SysUser user = getOrThrow(id);
        checkClassRule(request.role(), request.classId());
        if (id.equals(SecurityUtils.currentUser().id())
                && (request.status() != 1 || request.role() != Role.ADMIN)) {
            throw BusinessException.conflict("You cannot disable your own account or remove your own admin role");
        }
        if (user.getRole() == Role.ADVISOR && request.role() != Role.ADVISOR) {
            advisorClassMapper.delete(new LambdaQueryWrapper<AdvisorClass>().eq(AdvisorClass::getAdvisorId, id));
        }
        user.setRealName(request.realName().trim());
        user.setRole(request.role());
        user.setClassId(request.classId());
        user.setStatus(request.status());
        // updateById skips null fields, so a class is cleared with an explicit update.
        sysUserMapper.updateById(user);
        if (request.classId() == null) {
            sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                    .eq(SysUser::getId, id)
                    .set(SysUser::getClassId, null));
        }
        return view(id);
    }

    public void resetPassword(Long id, String newPassword) {
        SysUser user = getOrThrow(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(user);
    }

    /**
     * Replaces the list of classes an advisor is responsible for.
     *
     * @throws BusinessException 409 if the user is not an advisor, 400 if a class does not exist
     */
    @Transactional
    public UserView assignClasses(Long advisorId, AdvisorClassesRequest request) {
        SysUser user = getOrThrow(advisorId);
        if (user.getRole() != Role.ADVISOR) {
            throw BusinessException.conflict("Classes can only be assigned to advisors");
        }
        Set<Long> classIds = new LinkedHashSet<>(request.classIds());
        if (!classIds.isEmpty() && clazzMapper.selectBatchIds(classIds).size() != classIds.size()) {
            throw BusinessException.badRequest("Class does not exist");
        }
        advisorClassMapper.delete(new LambdaQueryWrapper<AdvisorClass>().eq(AdvisorClass::getAdvisorId, advisorId));
        for (Long classId : classIds) {
            AdvisorClass link = new AdvisorClass();
            link.setAdvisorId(advisorId);
            link.setClassId(classId);
            advisorClassMapper.insert(link);
        }
        return view(advisorId);
    }

    /** Returns the user or throws 404. */
    public SysUser getOrThrow(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("User not found");
        }
        return user;
    }

    /** Students and class reps need an existing class; advisors and admins must have none. */
    private void checkClassRule(Role role, Long classId) {
        boolean needsClass = role == Role.STUDENT || role == Role.CLASS_REP;
        if (needsClass && classId == null) {
            throw BusinessException.badRequest("Students and class representatives must have a class");
        }
        if (!needsClass && classId != null) {
            throw BusinessException.badRequest("Advisors and administrators cannot belong to a class");
        }
        if (classId != null && clazzMapper.selectById(classId) == null) {
            throw BusinessException.badRequest("Class does not exist");
        }
    }

    private UserView view(Long id) {
        SysUser user = getOrThrow(id);
        Clazz clazz = user.getClassId() == null ? null : clazzMapper.selectById(user.getClassId());
        List<Long> classIds = advisorClassMapper.selectList(
                        new LambdaQueryWrapper<AdvisorClass>().eq(AdvisorClass::getAdvisorId, id))
                .stream().map(AdvisorClass::getClassId).sorted().toList();
        return toView(user, clazz == null ? null : clazz.getName(), classIds);
    }

    private static UserView toView(SysUser u, String className, List<Long> advisorClassIds) {
        return new UserView(u.getId(), u.getUsername(), u.getRealName(), u.getRole(), u.getClassId(),
                className, u.getStatus(), advisorClassIds);
    }
}
