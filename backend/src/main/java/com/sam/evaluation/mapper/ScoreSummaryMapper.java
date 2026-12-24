package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.common.CategoryType;
import com.sam.evaluation.dto.ScoreResultView;
import com.sam.evaluation.entity.ScoreSummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * Data access for {@code score_summary}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface ScoreSummaryMapper extends BaseMapper<ScoreSummary> {
    List<ScoreResultView.ClassOption> selectClassOptions(@Param("classIds") List<Long> classIds);

    List<CalculationItem> selectCalculationItems(@Param("periodId") Long periodId,
            @Param("classIds") Collection<Long> classIds, @Param("studentIds") Collection<Long> studentIds);

    void upsert(ScoreSummary summary);

    List<RankChange> selectRankChanges(@Param("periodId") Long periodId, @Param("classIds") Collection<Long> classIds);

    boolean hasCompleteMajorPublication(@Param("periodId") Long periodId, @Param("majorId") Long majorId);

    List<ScoreResultView.RankingRow> selectRankings(@Param("periodId") Long periodId,
            @Param("classIds") List<Long> classIds, @Param("majorId") Long majorId);

    ScoreSummary selectCurrentSummary(@Param("periodId") Long periodId, @Param("studentId") Long studentId,
                                      @Param("classId") Long classId);

    List<BucketCount> countPublishedScores(@Param("periodId") Long periodId, @Param("classIds") List<Long> classIds);

    record BucketCount(int bucket, long count) {}

    record CalculationItem(Long studentId, Long classId, Long majorId, String name, CategoryType type,
                           BigDecimal points, BigDecimal weight, BigDecimal maximum) {}

    record RankChange(Long id, int classRank, int majorRank) {}
}
