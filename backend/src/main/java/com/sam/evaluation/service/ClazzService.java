package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.ClassRequest;
import com.sam.evaluation.dto.ClassView;
import com.sam.evaluation.entity.AdvisorClass;
import com.sam.evaluation.entity.Clazz;
import com.sam.evaluation.entity.Major;
import com.sam.evaluation.entity.SysUser;
import com.sam.evaluation.mapper.AdvisorClassMapper;
import com.sam.evaluation.mapper.ClazzMapper;
import com.sam.evaluation.mapper.MajorMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Creating, editing, listing and deleting classes (admin only).
 */
@Service
public class ClazzService {

    private final ClazzMapper clazzMapper;
    private final MajorMapper majorMapper;
    private final SysUserMapper sysUserMapper;
    private final AdvisorClassMapper advisorClassMapper;

    public ClazzService(ClazzMapper clazzMapper, MajorMapper majorMapper, SysUserMapper sysUserMapper,
                        AdvisorClassMapper advisorClassMapper) {
        this.clazzMapper = clazzMapper;
        this.majorMapper = majorMapper;
        this.sysUserMapper = sysUserMapper;
        this.advisorClassMapper = advisorClassMapper;
    }

    /** All classes with their major name and student count, ordered by id. */
    public List<ClassView> list() {
        List<Clazz> classes = clazzMapper.selectList(new LambdaQueryWrapper<Clazz>().orderByAsc(Clazz::getId));
        Map<Long, String> majorNames = majorMapper.selectList(null).stream()
                .collect(Collectors.toMap(Major::getId, Major::getName));
        // One query for all students instead of one count per class.
        Map<Long, Long> studentCounts = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .in(SysUser::getRole, Role.STUDENT, Role.CLASS_REP))
                .stream()
                .collect(Collectors.groupingBy(SysUser::getClassId, Collectors.counting()));
        return classes.stream()
                .map(c -> toView(c, majorNames.get(c.getMajorId()), studentCounts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    public ClassView create(ClassRequest request) {
        Clazz clazz = new Clazz();
        apply(clazz, request, null);
        clazzMapper.insert(clazz);
        return view(clazz.getId());
    }

    public ClassView update(Long id, ClassRequest request) {
        Clazz clazz = getOrThrow(id);
        apply(clazz, request, id);
        clazzMapper.updateById(clazz);
        return view(id);
    }

    /**
     * Deletes a class without students. Advisor assignments to it are removed as well.
     *
     * @throws BusinessException 409 if students or class representatives still belong to it
     */
    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        Long members = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getClassId, id));
        if (members > 0) {
            throw BusinessException.conflict("This class still has " + members + " students");
        }
        advisorClassMapper.delete(new LambdaQueryWrapper<AdvisorClass>().eq(AdvisorClass::getClassId, id));
        clazzMapper.deleteById(id);
    }

    /** Returns the class or throws 404. */
    public Clazz getOrThrow(Long id) {
        Clazz clazz = clazzMapper.selectById(id);
        if (clazz == null) {
            throw BusinessException.notFound("Class not found");
        }
        return clazz;
    }

    /** Validates the request and copies it into the entity. */
    private void apply(Clazz clazz, ClassRequest request, Long ownId) {
        String name = request.name().trim();
        if (majorMapper.selectById(request.majorId()) == null) {
            throw BusinessException.badRequest("Major does not exist");
        }
        Long sameName = clazzMapper.selectCount(new LambdaQueryWrapper<Clazz>()
                .eq(Clazz::getName, name)
                .ne(ownId != null, Clazz::getId, ownId));
        if (sameName > 0) {
            throw BusinessException.conflict("A class with this name already exists");
        }
        clazz.setName(name);
        clazz.setMajorId(request.majorId());
        clazz.setGradeYear(request.gradeYear());
    }

    private ClassView view(Long id) {
        Clazz clazz = getOrThrow(id);
        Major major = majorMapper.selectById(clazz.getMajorId());
        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getClassId, id)
                .in(SysUser::getRole, Role.STUDENT, Role.CLASS_REP));
        return toView(clazz, major.getName(), count);
    }

    private static ClassView toView(Clazz c, String majorName, long studentCount) {
        return new ClassView(c.getId(), c.getName(), c.getMajorId(), majorName, c.getGradeYear(), studentCount);
    }
}
