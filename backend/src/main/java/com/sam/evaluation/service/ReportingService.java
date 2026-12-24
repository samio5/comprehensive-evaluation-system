package com.sam.evaluation.service;

import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.StatisticsView;
import com.sam.evaluation.dto.StatisticsView.CategoryCount;
import com.sam.evaluation.dto.StatisticsView.ScoreBucket;
import com.sam.evaluation.dto.StatisticsView.StatusCount;
import com.sam.evaluation.mapper.BonusApplicationMapper;
import com.sam.evaluation.mapper.BonusApplicationMapper.SubmissionCount;
import com.sam.evaluation.mapper.ScoreSummaryMapper;
import com.sam.evaluation.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ReportingService {
    // Positions match the CASE expression in ScoreSummaryMapper.xml.
    private static final List<String> BUCKETS = List.of("<0", "0–<60", "60–<70", "70–<80", "80–<90", "90–<100", "100+");
    private static final List<ApplicationStatus> REVIEW_STATUSES = List.of(
            ApplicationStatus.PENDING_REP, ApplicationStatus.PENDING_ADVISOR, ApplicationStatus.RETURNED,
            ApplicationStatus.APPROVED, ApplicationStatus.REJECTED);

    private final ScoreResultService results;
    private final PeriodService periods;
    private final ClazzService classes;
    private final MajorService majors;
    private final ScoreSummaryMapper summaries;
    private final BonusApplicationMapper applications;

    public ReportingService(ScoreResultService results, PeriodService periods, ClazzService classes,
                            MajorService majors, ScoreSummaryMapper summaries, BonusApplicationMapper applications) {
        this.results = results;
        this.periods = periods;
        this.classes = classes;
        this.majors = majors;
        this.summaries = summaries;
        this.applications = applications;
    }

    public byte[] rankingWorkbook(LoginUser actor, Long periodId, Long classId, Long majorId) {
        var rankings = results.rankings(actor, periodId, classId, majorId);
        var period = periods.getOrThrow(periodId);
        String scopeLabel = classId != null ? "Class" : "Major";
        String scopeName = classId != null ? classes.getOrThrow(classId).getName() : majors.getOrThrow(majorId).getName();
        return ReportWorkbook.rankings(period.getName(), scopeLabel, scopeName, rankings);
    }

    public byte[] studentWorkbook(LoginUser actor, Long periodId, Long studentId) {
        var score = results.breakdown(actor, periodId, studentId);
        if (score == null) {
            throw BusinessException.conflict("No published result for this student in the selected period");
        }
        return ReportWorkbook.student(periods.getOrThrow(periodId).getName(), score);
    }

    public StatisticsView statistics(LoginUser actor, Long periodId, Long classId, Long majorId) {
        List<Long> classIds = classId == null && majorId == null
                ? results.visibleClassIds(actor) : results.selectedClassIds(actor, classId, majorId);
        periods.getOrThrow(periodId);
        boolean hasClasses = classIds == null || !classIds.isEmpty();

        long[] bucketCounts = new long[BUCKETS.size()];
        if (hasClasses) {
            summaries.countPublishedScores(periodId, classIds)
                    .forEach(row -> bucketCounts[row.bucket()] = row.count());
        }
        List<ScoreBucket> distribution = new ArrayList<>();
        long published = 0;
        for (int index = 0; index < BUCKETS.size(); index++) {
            long count = bucketCounts[index];
            distribution.add(new ScoreBucket(BUCKETS.get(index), count));
            published += count;
        }

        var categories = new LinkedHashMap<Long, CategoryCount>();
        var statuses = new EnumMap<ApplicationStatus, Long>(ApplicationStatus.class);
        long submitted = 0;
        List<SubmissionCount> submissions = hasClasses ? applications.countSubmissions(periodId, classIds) : List.of();
        for (SubmissionCount row : submissions) {
            categories.merge(row.categoryId(), new CategoryCount(row.categoryId(), row.categoryName(), row.count()),
                    (first, next) -> new CategoryCount(first.categoryId(), first.name(), first.count() + next.count()));
            statuses.merge(row.status(), row.count(), Long::sum);
            submitted += row.count();
        }
        List<StatusCount> progress = REVIEW_STATUSES.stream()
                .map(status -> new StatusCount(status, statuses.getOrDefault(status, 0L))).toList();
        return new StatisticsView(published, distribution, submitted, List.copyOf(categories.values()), progress);
    }
}
