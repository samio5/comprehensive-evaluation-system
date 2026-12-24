package com.sam.evaluation.service;

import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.ReviewBatchRequest;
import com.sam.evaluation.dto.ReviewDecisionRequest;
import com.sam.evaluation.dto.ReviewDecisionRequest.Action;
import com.sam.evaluation.dto.ReviewQueueView;
import com.sam.evaluation.entity.BonusApplication;
import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.mapper.BonusApplicationMapper;
import com.sam.evaluation.mapper.ClazzMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.LoginUser;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
public class ReviewService {

    private final ApplicationService applicationService;
    private final BonusApplicationMapper applicationMapper;
    private final DataScopeService dataScopeService;
    private final SysUserMapper userMapper;
    private final ClazzMapper clazzMapper;
    private final CategoryService categoryService;
    private final ScoreCalculationService calculation;

    public ReviewService(ApplicationService applicationService, BonusApplicationMapper applicationMapper,
                         DataScopeService dataScopeService, SysUserMapper userMapper, ClazzMapper clazzMapper,
                         CategoryService categoryService, ScoreCalculationService calculation) {
        this.applicationService = applicationService;
        this.applicationMapper = applicationMapper;
        this.dataScopeService = dataScopeService;
        this.userMapper = userMapper;
        this.clazzMapper = clazzMapper;
        this.categoryService = categoryService;
        this.calculation = calculation;
    }

    @Transactional(readOnly = true)
    public ReviewQueueView queue(LoginUser user, Long classId) {
        ApplicationStatus status = reviewStatus(user);
        List<Long> classIds = user.role() == Role.ADVISOR ? dataScopeService.advisorClassIds(user.id())
                : Stream.ofNullable(user.classId()).toList();
        if (classId != null && !classIds.contains(classId)) {
            throw BusinessException.forbidden("You do not have access to this class");
        }
        if (classIds.isEmpty()) {
            return new ReviewQueueView(List.of(), List.of());
        }
        List<ReviewQueueView.ClassOption> classes = clazzMapper.selectBatchIds(classIds).stream()
                .map(clazz -> new ReviewQueueView.ClassOption(clazz.getId(), clazz.getName()))
                .sorted(Comparator.comparing(ReviewQueueView.ClassOption::name)).toList();
        List<Long> selectedClasses = classId == null ? classIds : List.of(classId);
        return new ReviewQueueView(classes, applicationService.toViews(
                applicationMapper.selectReviewQueue(status, selectedClasses, user.id())));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void decide(LoginUser user, Long id, ReviewDecisionRequest request) {
        try {
            BonusApplication application = applicationService.getOrThrow(id);
            EvalPeriod period = null;
            if (user.role() == Role.ADVISOR && request.action() == Action.CONFIRM) {
                dataScopeService.checkClassAccess(user, userMapper.selectById(application.getStudentId()).getClassId());
                period = calculation.lockPeriod(application.getPeriodId());
            }
            Long classId = applyDecision(user, application, request);
            if (period != null) {
                calculation.refresh(period, List.of(clazzMapper.selectById(classId).getMajorId()));
            }
        } catch (ConcurrencyFailureException e) {
            throw BusinessException.conflict("This application was changed by someone else; please reload");
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void confirmBatch(LoginUser user, ReviewBatchRequest request) {
        if (user.role() != Role.ADVISOR) {
            throw BusinessException.forbidden("Only advisors can confirm a batch");
        }
        // Acquire application write locks in the same order across competing batches.
        List<ReviewBatchRequest.Item> items = request.items();
        List<Integer> indexes = IntStream.range(0, items.size()).boxed()
                .sorted(Comparator.comparing(index -> items.get(index).applicationId())).toList();
        Map<Long, EvalPeriod> periods = new LinkedHashMap<>();
        try {
            // Lock periods before decisions, in the same order across overlapping batches.
            var ids = items.stream().map(ReviewBatchRequest.Item::applicationId).distinct().toList();
            applicationMapper.selectBatchIds(ids).stream().map(BonusApplication::getPeriodId).distinct().sorted()
                    .forEach(id -> periods.put(id, calculation.lockPeriod(id)));
        } catch (ConcurrencyFailureException e) {
            throw BusinessException.conflict("Scores are being updated. Please retry the batch.");
        }
        Map<Long, Set<Long>> affectedMajors = new LinkedHashMap<>();
        Set<Long> seen = new HashSet<>();
        for (int index : indexes) {
            ReviewBatchRequest.Item item = items.get(index);
            String prefix = "Batch item " + (index + 1) + ": ";
            try {
                if (!seen.add(item.applicationId())) {
                    throw BusinessException.badRequest("The application occurs more than once");
                }
                BonusApplication application = applicationService.getOrThrow(item.applicationId());
                Long classId = applyDecision(user, application,
                        new ReviewDecisionRequest(Action.CONFIRM, item.version(), null, item.finalPoints()));
                affectedMajors.computeIfAbsent(application.getPeriodId(), ignored -> new HashSet<>())
                        .add(clazzMapper.selectById(classId).getMajorId());
            } catch (BusinessException e) {
                if (e.getCode() == 403 || e.getCode() == 404) {
                    throw BusinessException.forbidden(prefix + "Application is not available for your review");
                }
                throw new BusinessException(e.getCode(), prefix + e.getMessage());
            } catch (ConcurrencyFailureException e) {
                throw BusinessException.conflict(prefix + "The application changed; please reload");
            }
        }
        periods.forEach((id, period) -> {
            if (affectedMajors.containsKey(id)) {
                calculation.refresh(period, affectedMajors.get(id));
            }
        });
    }

    private Long applyDecision(LoginUser user, BonusApplication application, ReviewDecisionRequest request) {
        ApplicationStatus expected = reviewStatus(user);
        Long classId = userMapper.selectById(application.getStudentId()).getClassId();
        dataScopeService.checkClassAccess(user, classId);
        if (application.getStudentId().equals(user.id())) {
            throw BusinessException.forbidden("You cannot review your own application");
        }
        if (!application.getVersion().equals(request.version()) || application.getStatus() != expected) {
            throw BusinessException.conflict("This application is no longer at the selected review step; please reload");
        }

        ApplicationStatus target = switch (request.action()) {
            case APPROVE -> ApplicationStatus.PENDING_ADVISOR;
            case CONFIRM -> ApplicationStatus.APPROVED;
            case RETURN -> ApplicationStatus.RETURNED;
            case REJECT -> ApplicationStatus.REJECTED;
        };
        if (!expected.canTransitionTo(target)) {
            throw BusinessException.conflict("This decision is unavailable at your review tier");
        }
        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().strip();
        if ((request.action() == Action.RETURN || request.action() == Action.REJECT) && comment == null) {
            throw BusinessException.badRequest("A comment is required when returning or rejecting an application");
        }
        if (request.action() == Action.CONFIRM) {
            application.setFinalPoints(finalPoints(application, request.finalPoints()));
        } else if (request.finalPoints() != null) {
            throw BusinessException.badRequest("Final points can only be set on confirmation");
        }
        int tier = user.role() == Role.CLASS_REP ? 1 : 2;
        applicationService.changeStatus(application, target, user.id(), tier, request.action().name(), comment);
        return classId;
    }

    private BigDecimal finalPoints(BonusApplication application, BigDecimal requested) {
        BigDecimal maximum = categoryService.getCategoryOrThrow(application.getCategoryId()).getMaxPoints();
        if (requested == null) {
            return application.getClaimedPoints().min(maximum);
        }
        if (requested.compareTo(maximum) > 0) {
            throw BusinessException.badRequest("Final points exceed the category maximum of "
                    + maximum.stripTrailingZeros().toPlainString());
        }
        return requested;
    }

    private ApplicationStatus reviewStatus(LoginUser user) {
        ApplicationStatus status = user.role().reviewStatus();
        if (status == null) {
            throw BusinessException.forbidden("You do not have a review role");
        }
        return status;
    }
}
