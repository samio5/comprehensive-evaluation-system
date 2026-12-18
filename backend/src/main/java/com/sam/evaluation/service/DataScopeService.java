package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.entity.AdvisorClass;
import com.sam.evaluation.mapper.AdvisorClassMapper;
import com.sam.evaluation.security.LoginUser;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The single place that decides which classes a user may see (spec section 6).
 * Students and class reps: their own class. Advisors: assigned classes. Admins: all classes.
 */
@Service
public class DataScopeService {

    private final AdvisorClassMapper advisorClassMapper;

    public DataScopeService(AdvisorClassMapper advisorClassMapper) {
        this.advisorClassMapper = advisorClassMapper;
    }

    /**
     * Checks that the user may access data of the given class.
     *
     * @throws BusinessException 403 if not
     */
    public void checkClassAccess(LoginUser user, Long classId) {
        if (!canAccessClass(user, classId)) {
            throw BusinessException.forbidden("You do not have access to this class");
        }
    }

    public boolean canAccessClass(LoginUser user, Long classId) {
        if (classId == null) {
            return false;
        }
        return switch (user.role()) {
            case ADMIN -> true;
            case ADVISOR -> advisorClassIds(user.id()).contains(classId);
            case STUDENT, CLASS_REP -> classId.equals(user.classId());
        };
    }

    /** Ids of the classes assigned to an advisor. */
    public List<Long> advisorClassIds(Long advisorId) {
        return advisorClassMapper.selectList(new LambdaQueryWrapper<AdvisorClass>()
                        .eq(AdvisorClass::getAdvisorId, advisorId))
                .stream().map(AdvisorClass::getClassId).toList();
    }
}
