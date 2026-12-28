package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.common.CategoryType;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.dto.ApplicationDetail;
import com.sam.evaluation.dto.ApplicationRequest;
import com.sam.evaluation.dto.ApplicationView;
import com.sam.evaluation.entity.Attachment;
import com.sam.evaluation.entity.BonusApplication;
import com.sam.evaluation.entity.Clazz;
import com.sam.evaluation.entity.EvalCategory;
import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.entity.ReviewRecord;
import com.sam.evaluation.entity.ScoreRule;
import com.sam.evaluation.entity.SysUser;
import com.sam.evaluation.mapper.AttachmentMapper;
import com.sam.evaluation.mapper.BonusApplicationMapper;
import com.sam.evaluation.mapper.ClazzMapper;
import com.sam.evaluation.mapper.EvalCategoryMapper;
import com.sam.evaluation.mapper.EvalPeriodMapper;
import com.sam.evaluation.mapper.ReviewRecordMapper;
import com.sam.evaluation.mapper.ScoreRuleMapper;
import com.sam.evaluation.mapper.SysUserMapper;
import com.sam.evaluation.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Bonus applications: the student's own actions (create, edit, delete, submit), reading lists and
 * details with data-scope checks, and the shared status-change step that writes the audit trail.
 */
@Service
public class ApplicationService {

    /** Tier written to {@code review_record} for the student's own actions. */
    private static final int TIER_STUDENT = 0;

    private final BonusApplicationMapper applicationMapper;
    private final AttachmentMapper attachmentMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final EvalCategoryMapper categoryMapper;
    private final ScoreRuleMapper ruleMapper;
    private final EvalPeriodMapper periodMapper;
    private final SysUserMapper userMapper;
    private final ClazzMapper clazzMapper;
    private final PeriodService periodService;
    private final DataScopeService dataScopeService;

    public ApplicationService(BonusApplicationMapper applicationMapper, AttachmentMapper attachmentMapper,
                              ReviewRecordMapper reviewRecordMapper, EvalCategoryMapper categoryMapper,
                              ScoreRuleMapper ruleMapper, EvalPeriodMapper periodMapper, SysUserMapper userMapper,
                              ClazzMapper clazzMapper, PeriodService periodService,
                              DataScopeService dataScopeService) {
        this.applicationMapper = applicationMapper;
        this.attachmentMapper = attachmentMapper;
        this.reviewRecordMapper = reviewRecordMapper;
        this.categoryMapper = categoryMapper;
        this.ruleMapper = ruleMapper;
        this.periodMapper = periodMapper;
        this.userMapper = userMapper;
        this.clazzMapper = clazzMapper;
        this.periodService = periodService;
        this.dataScopeService = dataScopeService;
    }

    /** The current user's own applications, newest first, with optional filters. */
    public List<ApplicationView> listMine(LoginUser user, ApplicationStatus status, Long categoryId, String keyword) {
        List<BonusApplication> applications = applicationMapper.selectList(new LambdaQueryWrapper<BonusApplication>()
                .eq(BonusApplication::getStudentId, user.id())
                .eq(status != null, BonusApplication::getStatus, status)
                .eq(categoryId != null, BonusApplication::getCategoryId, categoryId)
                .like(keyword != null && !keyword.isBlank(), BonusApplication::getTitle, keyword == null ? null : keyword.trim())
                .orderByDesc(BonusApplication::getUpdatedAt).orderByDesc(BonusApplication::getId));
        return toViews(applications);
    }

    /**
     * Full detail of one application.
     *
     * @throws BusinessException 404 if it does not exist, 403 if the user may not see it
     */
    @Transactional(readOnly = true)
    public ApplicationDetail detail(LoginUser user, Long id) {
        BonusApplication application = getOrThrow(id);
        SysUser student = userMapper.selectById(application.getStudentId());
        checkCanView(user, application, student);

        EvalCategory category = categoryMapper.selectById(application.getCategoryId());
        ScoreRule rule = ruleMapper.selectById(application.getRuleId());
        EvalPeriod period = periodMapper.selectById(application.getPeriodId());
        Clazz clazz = student.getClassId() == null ? null : clazzMapper.selectById(student.getClassId());

        List<ApplicationDetail.AttachmentView> attachments = attachmentsOf(id).stream()
                .map(a -> new ApplicationDetail.AttachmentView(a.getId(), a.getOriginalName(), a.getFileSize(),
                        a.getContentType(), a.getCreatedAt()))
                .toList();

        List<ReviewRecord> records = reviewRecordMapper.listChronological(id);
        Map<Long, String> legacyNames = userNames(records.stream().filter(r -> r.getReviewerName() == null)
                .map(ReviewRecord::getReviewerId).toList());
        List<ApplicationDetail.ReviewView> reviews = records.stream()
                .map(r -> new ApplicationDetail.ReviewView(r.getId(), r.getReviewerId(),
                        r.getReviewerName() == null ? legacyNames.get(r.getReviewerId()) : r.getReviewerName(),
                        r.getReviewerName() != null, r.getTier(), r.getAction(), r.getFromStatus(),
                        r.getToStatus(), r.getComment(), r.getCreatedAt()))
                .toList();

        return new ApplicationDetail(application.getId(), student.getId(), student.getRealName(),
                student.getClassId(), clazz == null ? null : clazz.getName(),
                application.getPeriodId(), period == null ? null : period.getName(),
                application.getCategoryId(), category.getName(), category.getMaxPoints(),
                application.getRuleId(), rule.getName(), rule.getDefaultPoints(),
                application.getTitle(), application.getDescription(), application.getClaimedPoints(),
                application.getFinalPoints(), application.getStatus(), application.getVersion(),
                application.getCreatedAt(), application.getUpdatedAt(), attachments, reviews);
    }

    /**
     * Creates a draft in the active period.
     *
     * @throws BusinessException 403 for advisors and admins, 409 with no active period or a duplicate
     */
    @Transactional
    public ApplicationDetail create(LoginUser user, ApplicationRequest request) {
        if (user.role() != Role.STUDENT && user.role() != Role.CLASS_REP) {
            throw BusinessException.forbidden("Only students can create applications");
        }
        EvalPeriod period = periodService.getActiveOrThrow();
        BonusApplication application = new BonusApplication();
        application.setStudentId(user.id());
        application.setPeriodId(period.getId());
        application.setStatus(ApplicationStatus.DRAFT);
        applyRequest(application, request);
        checkNotDuplicate(application);
        applicationMapper.insert(application);
        return detail(user, application.getId());
    }

    /**
     * Edits the owner's application while it is a draft or returned.
     *
     * @throws BusinessException 409 if it is under review or was changed in the meantime
     */
    @Transactional
    public ApplicationDetail update(LoginUser user, Long id, ApplicationRequest request) {
        BonusApplication application = getOwnEditable(user, id);
        if (request.version() == null) {
            throw BusinessException.badRequest("version: must not be null");
        }
        if (!request.version().equals(application.getVersion())) {
            throw BusinessException.conflict("This application was changed by someone else; please reload");
        }
        applyRequest(application, request);
        checkNotDuplicate(application);
        saveWithLock(application);
        return detail(user, id);
    }

    /**
     * Deletes the owner's draft. Its files are removed by the caller.
     *
     * @return the attachments the draft had, so their files can be deleted from disk
     * @throws BusinessException 409 if it is not a draft
     */
    @Transactional
    public List<Attachment> delete(LoginUser user, Long id) {
        BonusApplication application = getOwn(user, id);
        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw BusinessException.conflict("Only drafts can be deleted");
        }
        List<Attachment> attachments = attachmentsOf(id);
        if (applicationMapper.deleteUnsubmittedDraft(id, application.getVersion()) == 0) {
            throw BusinessException.conflict("Only unchanged drafts without review history can be deleted; please reload");
        }
        return attachments;
    }

    /**
     * Sends a draft or returned application to the class representative.
     *
     * @throws BusinessException 400 without a proof file, 409 if the status does not allow it
     */
    @Transactional
    public ApplicationDetail submit(LoginUser user, Long id) {
        BonusApplication application = getOwn(user, id);
        if (!application.getStatus().canTransitionTo(ApplicationStatus.PENDING_REP)) {
            throw BusinessException.conflict("This application cannot be submitted in status " + application.getStatus());
        }
        if (attachmentsOf(id).isEmpty()) {
            throw BusinessException.badRequest("Attach at least one proof file before submitting");
        }
        checkNotDuplicate(application);
        changeStatus(application, ApplicationStatus.PENDING_REP, user.id(), TIER_STUDENT, "SUBMIT", null);
        return detail(user, id);
    }

    /**
     * Moves an application to a new status and records who did it. Every status change goes
     * through here.
     *
     * @throws BusinessException 409 if the transition is not allowed or the row changed meanwhile
     */
    void changeStatus(BonusApplication application, ApplicationStatus target, Long actorId, int tier,
                      String action, String comment) {
        ApplicationStatus from = application.getStatus();
        if (!from.canTransitionTo(target)) {
            throw BusinessException.conflict("Cannot change status from " + from + " to " + target);
        }
        application.setStatus(target);
        saveWithLock(application);

        ReviewRecord record = new ReviewRecord();
        record.setApplicationId(application.getId());
        record.setReviewerId(actorId);
        record.setReviewerName(userMapper.selectById(actorId).getRealName());
        record.setTier(tier);
        record.setAction(action);
        record.setFromStatus(from);
        record.setToStatus(target);
        record.setComment(comment);
        reviewRecordMapper.append(record);
    }

    /**
     * Loads an application the owner may still change.
     *
     * @throws BusinessException 403 if not the owner, 409 if under review or finished
     */
    public BonusApplication getOwnEditable(LoginUser user, Long id) {
        BonusApplication application = getOwn(user, id);
        if (!application.getStatus().isEditable()) {
            throw BusinessException.conflict("This application is " + application.getStatus() + " and can no longer be changed");
        }
        return application;
    }

    /** Owners and administrators can read applications. Reviewers can read work at their tier. */
    public void checkCanView(LoginUser user, BonusApplication application, SysUser student) {
        if (application.getStudentId().equals(user.id()) || user.role() == Role.ADMIN) {
            return;
        }
        if (application.getStatus() != user.role().reviewStatus()) {
            throw BusinessException.forbidden("This application is not available for your review");
        }
        dataScopeService.checkClassAccess(user, student == null ? null : student.getClassId());
    }

    public BonusApplication getOrThrow(Long id) {
        BonusApplication application = applicationMapper.selectById(id);
        if (application == null) {
            throw BusinessException.notFound("Application not found");
        }
        return application;
    }

    /** Converts applications to list rows, loading all names with one query per table. */
    public List<ApplicationView> toViews(List<BonusApplication> applications) {
        if (applications.isEmpty()) {
            return List.of();
        }
        Map<Long, SysUser> students = byId(userMapper.selectBatchIds(ids(applications, BonusApplication::getStudentId)), SysUser::getId);
        List<Long> classIds = students.values().stream().map(SysUser::getClassId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> classNames = classIds.isEmpty() ? Map.of() : clazzMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(Clazz::getId, Clazz::getName));
        Map<Long, String> periodNames = periodMapper.selectBatchIds(ids(applications, BonusApplication::getPeriodId))
                .stream().collect(Collectors.toMap(EvalPeriod::getId, EvalPeriod::getName));
        Map<Long, String> categoryNames = categoryMapper.selectBatchIds(ids(applications, BonusApplication::getCategoryId))
                .stream().collect(Collectors.toMap(EvalCategory::getId, EvalCategory::getName));
        Map<Long, String> ruleNames = ruleMapper.selectBatchIds(ids(applications, BonusApplication::getRuleId))
                .stream().collect(Collectors.toMap(ScoreRule::getId, ScoreRule::getName));
        Map<Long, Long> attachmentCounts = attachmentMapper.selectList(new LambdaQueryWrapper<Attachment>()
                        .select(Attachment::getApplicationId)
                        .in(Attachment::getApplicationId, ids(applications, BonusApplication::getId)))
                .stream().collect(Collectors.groupingBy(Attachment::getApplicationId, Collectors.counting()));

        return applications.stream().map(a -> {
            SysUser student = students.get(a.getStudentId());
            Long classId = student == null ? null : student.getClassId();
            return new ApplicationView(a.getId(), a.getStudentId(), student == null ? null : student.getRealName(),
                    classId, classNames.get(classId), a.getPeriodId(), periodNames.get(a.getPeriodId()),
                    a.getCategoryId(), categoryNames.get(a.getCategoryId()), a.getRuleId(), ruleNames.get(a.getRuleId()),
                    a.getTitle(), a.getClaimedPoints(), a.getFinalPoints(), a.getStatus(), a.getVersion(),
                    attachmentCounts.getOrDefault(a.getId(), 0L), a.getUpdatedAt());
        }).toList();
    }

    public List<Attachment> attachmentsOf(Long applicationId) {
        return attachmentMapper.selectList(new LambdaQueryWrapper<Attachment>()
                .eq(Attachment::getApplicationId, applicationId).orderByAsc(Attachment::getId));
    }

    private BonusApplication getOwn(LoginUser user, Long id) {
        BonusApplication application = getOrThrow(id);
        if (!application.getStudentId().equals(user.id())) {
            throw BusinessException.forbidden("You can only change your own applications");
        }
        return application;
    }

    /** Copies the form fields after checking category, rule and points. */
    private void applyRequest(BonusApplication application, ApplicationRequest request) {
        EvalCategory category = categoryMapper.selectById(request.categoryId());
        if (category == null || category.getEnabled() != 1 || category.getType() != CategoryType.BONUS) {
            throw BusinessException.badRequest("Choose an enabled bonus category");
        }
        ScoreRule rule = ruleMapper.selectById(request.ruleId());
        if (rule == null || rule.getEnabled() != 1 || !rule.getCategoryId().equals(category.getId())) {
            throw BusinessException.badRequest("Choose an enabled rule of the selected category");
        }
        if (request.claimedPoints().compareTo(category.getMaxPoints()) > 0) {
            throw BusinessException.badRequest("Points exceed the category maximum of "
                    + category.getMaxPoints().stripTrailingZeros().toPlainString());
        }
        application.setCategoryId(category.getId());
        application.setRuleId(rule.getId());
        application.setTitle(request.title().trim());
        application.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().trim());
        application.setClaimedPoints(request.claimedPoints());
    }

    /** Throws 409 if the student already has a non-rejected application with the same rule and title. */
    private void checkNotDuplicate(BonusApplication application) {
        String title = normalize(application.getTitle());
        boolean duplicate = applicationMapper.selectList(new LambdaQueryWrapper<BonusApplication>()
                        .eq(BonusApplication::getStudentId, application.getStudentId())
                        .eq(BonusApplication::getPeriodId, application.getPeriodId())
                        .eq(BonusApplication::getRuleId, application.getRuleId())
                        .ne(BonusApplication::getStatus, ApplicationStatus.REJECTED)
                        .ne(application.getId() != null, BonusApplication::getId, application.getId()))
                .stream().anyMatch(other -> normalize(other.getTitle()).equals(title));
        if (duplicate) {
            throw BusinessException.conflict("You already have an application with this rule and title");
        }
    }

    /** Updates the row; 0 changed rows means another request changed it first. */
    private void saveWithLock(BonusApplication application) {
        if (applicationMapper.updateById(application) == 0) {
            throw BusinessException.conflict("This application was changed by someone else; please reload");
        }
    }

    private static String normalize(String title) {
        return title.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private Map<Long, String> userNames(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(ids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
    }

    private static List<Long> ids(List<BonusApplication> applications, Function<BonusApplication, Long> getter) {
        return applications.stream().map(getter).distinct().toList();
    }

    private static <T> Map<Long, T> byId(List<T> items, Function<T, Long> getter) {
        return items.stream().collect(Collectors.toMap(getter, Function.identity()));
    }
}
