package com.sam.evaluation.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.RecalculateScoreRequest;
import com.sam.evaluation.dto.ScoreResultView;
import com.sam.evaluation.dto.ScoreResultView.ClassOption;
import com.sam.evaluation.entity.Clazz;
import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.entity.ScoreSummary;
import com.sam.evaluation.entity.SysUser;
import com.sam.evaluation.mapper.ScoreSummaryMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.LoginUser;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class ScoreResultService {
    private final DataScopeService scope;
    private final PeriodService periods;
    private final ClazzService classes;
    private final SysUserMapper users;
    private final ScoreSummaryMapper summaries;
    private final ScoreCalculationService calculation;
    private final ObjectMapper objectMapper;

    public ScoreResultService(DataScopeService scope, PeriodService periods, ClazzService classes,
                              SysUserMapper users, ScoreSummaryMapper summaries,
                              ScoreCalculationService calculation, ObjectMapper objectMapper) {
        this.scope = scope;
        this.periods = periods;
        this.classes = classes;
        this.users = users;
        this.summaries = summaries;
        this.calculation = calculation;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ScoreResultView.Options options(LoginUser actor) {
        List<EvalPeriod> allPeriods = periods.list();
        Long activeId = allPeriods.stream().filter(p -> p.getIsActive() == 1).map(EvalPeriod::getId)
                .findFirst().orElse(null);
        List<Long> visibleIds = visibleClassIds(actor);
        List<ClassOption> visibleClasses = visibleIds != null && visibleIds.isEmpty()
                ? List.of() : summaries.selectClassOptions(visibleIds);
        return new ScoreResultView.Options(activeId, allPeriods, visibleClasses);
    }

    @Transactional(readOnly = true)
    public List<ScoreResultView.RankingRow> rankings(LoginUser actor, Long periodId, Long classId, Long majorId) {
        List<Long> classIds = selectedClassIds(actor, classId, majorId);
        periods.getOrThrow(periodId);
        if (majorId != null && !summaries.hasCompleteMajorPublication(periodId, majorId)) {
            throw BusinessException.conflict("Major rankings need published results for every class in the same score mode");
        }
        return summaries.selectRankings(periodId, classIds, majorId);
    }

    @Transactional(readOnly = true)
    public ScoreResultView.Breakdown breakdown(LoginUser actor, Long periodId, Long studentId) {
        if (!isStaff(actor) && !actor.id().equals(studentId)) {
            throw BusinessException.forbidden("You can only view your own score breakdown");
        }
        SysUser student = users.selectById(studentId);
        boolean studentAccount = student != null && (student.getRole() == Role.STUDENT || student.getRole() == Role.CLASS_REP);
        if (actor.role() == Role.ADVISOR && (!studentAccount || !scope.canAccessClass(actor, student.getClassId()))) {
            throw BusinessException.forbidden("You do not have access to this student");
        }
        if (!studentAccount) {
            throw BusinessException.notFound("Student not found");
        }
        periods.getOrThrow(periodId);
        ScoreSummary summary = summaries.selectCurrentSummary(periodId, studentId, student.getClassId());
        if (summary == null) {
            return null;
        }
        Clazz clazz = classes.getOrThrow(student.getClassId());
        Integer majorRank = isStaff(actor) && summaries.hasCompleteMajorPublication(periodId, clazz.getMajorId())
                ? summary.getMajorRank() : null;
        return new ScoreResultView.Breakdown(studentId, student.getRealName(), clazz.getName(), periodId,
                summary.getScoreMode(), summary.getBaseScore(), summary.getBonusScore(), summary.getDeductionScore(),
                summary.getTotalScore(), summary.getClassRank(), majorRank,
                summary.getCalculatedAt(), readItems(summary));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recalculate(LoginUser actor, RecalculateScoreRequest request) {
        if (!isStaff(actor)) {
            throw BusinessException.forbidden("Only advisors and administrators can recalculate results");
        }
        List<Long> classIds = selectedClassIds(actor, request.classId(), request.majorId());
        try {
            EvalPeriod period = calculation.lockPeriod(request.periodId());
            calculation.refreshClasses(period, classIds);
        } catch (ConcurrencyFailureException e) {
            throw BusinessException.conflict("Scores are being updated. Please retry.");
        }
    }

    private List<Long> selectedClassIds(LoginUser actor, Long classId, Long majorId) {
        if ((classId == null) == (majorId == null)) {
            throw BusinessException.badRequest("Select exactly one class or major");
        }
        if (classId != null) {
            scope.checkClassAccess(actor, classId);
            classes.getOrThrow(classId);
            return List.of(classId);
        }
        if (!isStaff(actor)) {
            throw BusinessException.forbidden("Only staff can access major rankings");
        }
        List<Long> visibleIds = visibleClassIds(actor);
        List<Long> inMajor = visibleIds != null && visibleIds.isEmpty() ? List.of()
                : summaries.selectClassOptions(visibleIds).stream()
                        .filter(clazz -> Objects.equals(clazz.majorId(), majorId)).map(ClassOption::id).toList();
        if (inMajor.isEmpty()) {
            throw BusinessException.forbidden("You do not have access to this major");
        }
        return inMajor;
    }

    private List<Long> visibleClassIds(LoginUser actor) {
        return switch (actor.role()) {
            case ADMIN -> null;
            case ADVISOR -> scope.advisorClassIds(actor.id());
            case STUDENT, CLASS_REP -> List.of(actor.classId());
        };
    }

    private boolean isStaff(LoginUser actor) {
        return actor.role() == Role.ADVISOR || actor.role() == Role.ADMIN;
    }

    private List<ScoreResultView.Item> readItems(ScoreSummary summary) {
        try {
            return objectMapper.readValue(summary.getBreakdownJson(), new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not read the calculated score breakdown", e);
        }
    }
}
