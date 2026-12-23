package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.CategoryType;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.BaseScoreImportResult;
import com.sam.evaluation.dto.BaseScoreImportResult.RowError;
import com.sam.evaluation.dto.BaseScoreRequest;
import com.sam.evaluation.dto.DeductionRequest;
import com.sam.evaluation.dto.ScoreEntryView.ClassOption;
import com.sam.evaluation.dto.ScoreEntryView.Deduction;
import com.sam.evaluation.dto.ScoreEntryView.StudentScore;
import com.sam.evaluation.entity.BaseScore;
import com.sam.evaluation.entity.Clazz;
import com.sam.evaluation.entity.DeductionRecord;
import com.sam.evaluation.entity.EvalCategory;
import com.sam.evaluation.entity.SysUser;
import com.sam.evaluation.mapper.BaseScoreMapper;
import com.sam.evaluation.mapper.ClazzMapper;
import com.sam.evaluation.mapper.DeductionRecordMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ScoreEntryService {

    private final DataScopeService dataScopeService;
    private final PeriodService periodService;
    private final ClazzService clazzService;
    private final CategoryService categoryService;
    private final ClazzMapper clazzMapper;
    private final SysUserMapper userMapper;
    private final BaseScoreMapper baseScoreMapper;
    private final DeductionRecordMapper deductionMapper;

    public ScoreEntryService(DataScopeService dataScopeService, PeriodService periodService, ClazzService clazzService,
                             CategoryService categoryService, ClazzMapper clazzMapper, SysUserMapper userMapper,
                             BaseScoreMapper baseScoreMapper, DeductionRecordMapper deductionMapper) {
        this.dataScopeService = dataScopeService;
        this.periodService = periodService;
        this.clazzService = clazzService;
        this.categoryService = categoryService;
        this.clazzMapper = clazzMapper;
        this.userMapper = userMapper;
        this.baseScoreMapper = baseScoreMapper;
        this.deductionMapper = deductionMapper;
    }

    public List<ClassOption> classes(LoginUser actor) {
        checkRole(actor);
        var query = new LambdaQueryWrapper<Clazz>().orderByAsc(Clazz::getName, Clazz::getId);
        if (actor.role() == Role.ADVISOR) {
            List<Long> ids = dataScopeService.advisorClassIds(actor.id());
            if (ids.isEmpty()) {
                return List.of();
            }
            query.in(Clazz::getId, ids);
        }
        return clazzMapper.selectList(query).stream().map(c -> new ClassOption(c.getId(), c.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<StudentScore> roster(LoginUser actor, Long classId, Long periodId) {
        checkSelection(actor, classId, periodId);
        List<SysUser> students = userMapper.selectList(studentsInClass(classId).orderByAsc(SysUser::getUsername));
        Map<Long, BaseScore> scores = scores(periodId, students.stream().map(SysUser::getId).toList());
        return students.stream().map(s -> {
            BaseScore score = scores.get(s.getId());
            return new StudentScore(s.getId(), s.getUsername(), s.getRealName(),
                    score == null ? null : score.getAcademicScore());
        }).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void saveScores(LoginUser actor, Long classId, Long periodId, BaseScoreRequest request) {
        checkSelection(actor, classId, periodId);
        Map<Long, BigDecimal> changes = new LinkedHashMap<>();
        for (BaseScoreRequest.Item item : request.items()) {
            if (changes.putIfAbsent(item.studentId(), item.academicScore()) != null) {
                throw BusinessException.badRequest("A student appears more than once");
            }
        }
        List<Long> ids = changes.keySet().stream().sorted().toList();
        if (lockStudents(classId, ids).size() != ids.size()) {
            throw BusinessException.forbidden("A student is unavailable in the selected class");
        }
        applyScores(actor, periodId, changes, scores(periodId, ids));
    }

    @Transactional(readOnly = true)
    public byte[] template(LoginUser actor, Long classId, Long periodId) {
        List<StudentScore> students = roster(actor, classId, periodId);
        // For a roster larger than one import, provide the headers for separate batches.
        return BaseScoreWorkbook.template(classId, periodId,
                students.size() <= BaseScoreWorkbook.MAX_ROWS ? students : List.of());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BaseScoreImportResult importScores(LoginUser actor, Long classId, Long periodId,
                                               MultipartFile file, boolean overwrite) {
        checkSelection(actor, classId, periodId);
        List<BaseScoreWorkbook.Row> rows = BaseScoreWorkbook.read(file, classId, periodId);
        Map<String, SysUser> roster = userMapper.selectList(studentsInClass(classId)).stream()
                .collect(Collectors.toMap(SysUser::getUsername, Function.identity()));
        List<Long> ids = rows.stream().filter(row -> row.score() != null && roster.containsKey(row.studentNumber()))
                .map(row -> roster.get(row.studentNumber()).getId()).distinct().sorted().toList();
        Map<String, SysUser> locked = ids.isEmpty() ? Map.of() : lockStudents(classId, ids).stream()
                .collect(Collectors.toMap(SysUser::getUsername, Function.identity()));
        Map<Long, BaseScore> existing = scores(periodId, locked.values().stream().map(SysUser::getId).toList());
        List<RowError> errors = new ArrayList<>();
        var seen = new HashSet<String>();
        Map<Long, BigDecimal> changes = new LinkedHashMap<>();
        for (BaseScoreWorkbook.Row row : rows) {
            String number = row.studentNumber();
            String problem = row.error();
            SysUser student = row.score() == null ? roster.get(number) : locked.get(number);
            if (problem == null && !seen.add(number)) {
                problem = "The student number appears more than once";
            }
            if (problem == null && student == null) {
                problem = "Student number is unavailable in the selected class";
            }
            if (problem == null && row.score() != null) {
                BaseScore stored = existing.get(student.getId());
                if (!overwrite && stored != null && stored.getAcademicScore().compareTo(row.score()) != 0) {
                    problem = "A different score is already saved. Enable replacement to update it.";
                } else {
                    changes.put(student.getId(), row.score());
                }
            }
            if (problem != null) {
                errors.add(new RowError(row.number(), problem));
            }
        }
        if (!errors.isEmpty()) {
            return new BaseScoreImportResult(0, 0, errors);
        }
        if (changes.isEmpty()) {
            throw BusinessException.badRequest("Enter at least one academic score before importing");
        }
        int saved = applyScores(actor, periodId, changes, existing);
        return new BaseScoreImportResult(saved, changes.size() - saved, List.of());
    }

    public List<Deduction> deductions(LoginUser actor, Long classId, Long periodId) {
        checkSelection(actor, classId, periodId);
        return deductionMapper.selectForClass(classId, periodId);
    }

    @Transactional
    public void addDeduction(LoginUser actor, Long classId, Long periodId, DeductionRequest request) {
        checkSelection(actor, classId, periodId);
        if (lockStudents(classId, List.of(request.studentId())).isEmpty()) {
            throw BusinessException.forbidden("The student is unavailable in the selected class");
        }
        EvalCategory category = categoryService.getCategoryOrThrow(request.categoryId());
        if (category.getType() != CategoryType.DEDUCTION || category.getEnabled() != 1) {
            throw BusinessException.badRequest("Choose an enabled deduction category");
        }
        DeductionRecord record = new DeductionRecord();
        record.setStudentId(request.studentId());
        record.setPeriodId(periodId);
        record.setCategoryId(category.getId());
        record.setPoints(request.points());
        record.setReason(request.reason().strip());
        record.setEnteredBy(actor.id());
        deductionMapper.insert(record);
    }

    private void checkSelection(LoginUser actor, Long classId, Long periodId) {
        checkRole(actor);
        dataScopeService.checkClassAccess(actor, classId);
        clazzService.getOrThrow(classId);
        periodService.getOrThrow(periodId);
    }

    private List<SysUser> lockStudents(Long classId, List<Long> ids) {
        // Lock matching student rows before reading or changing their scores. A concurrent
        // score write or class transfer must finish before we use the student's current class.
        return userMapper.selectList(studentsInClass(classId).in(SysUser::getId, ids)
                .orderByAsc(SysUser::getId).last("FOR UPDATE"));
    }

    private Map<Long, BaseScore> scores(Long periodId, List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return baseScoreMapper.selectList(new LambdaQueryWrapper<BaseScore>()
                        .eq(BaseScore::getPeriodId, periodId).in(BaseScore::getStudentId, ids))
                .stream().collect(Collectors.toMap(BaseScore::getStudentId, Function.identity()));
    }

    private int applyScores(LoginUser actor, Long periodId, Map<Long, BigDecimal> changes, Map<Long, BaseScore> existing) {
        int changed = 0;
        for (var change : changes.entrySet()) {
            BaseScore stored = existing.get(change.getKey());
            if (stored != null && stored.getAcademicScore().compareTo(change.getValue()) == 0) {
                continue;
            }
            if (stored == null) {
                BaseScore score = new BaseScore();
                score.setStudentId(change.getKey());
                score.setPeriodId(periodId);
                score.setAcademicScore(change.getValue());
                score.setEnteredBy(actor.id());
                baseScoreMapper.insert(score);
            } else {
                BaseScore update = new BaseScore();
                update.setId(stored.getId());
                update.setAcademicScore(change.getValue());
                update.setEnteredBy(actor.id());
                baseScoreMapper.updateById(update);
            }
            changed++;
        }
        return changed;
    }

    private LambdaQueryWrapper<SysUser> studentsInClass(Long classId) {
        return new LambdaQueryWrapper<SysUser>().eq(SysUser::getClassId, classId)
                .in(SysUser::getRole, Role.STUDENT, Role.CLASS_REP);
    }

    private void checkRole(LoginUser actor) {
        if (actor.role() != Role.ADMIN && actor.role() != Role.ADVISOR) {
            throw BusinessException.forbidden("Only advisors and administrators can enter scores");
        }
    }
}
