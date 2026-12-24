package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.entity.BonusApplication;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Data access for {@code bonus_application}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface BonusApplicationMapper extends BaseMapper<BonusApplication> {

    @Delete("""
            DELETE FROM bonus_application
            WHERE id = #{id} AND status = 'DRAFT' AND version = #{version}
              AND NOT EXISTS (SELECT 1 FROM review_record WHERE application_id = #{id})
            """)
    int deleteUnsubmittedDraft(@Param("id") Long id, @Param("version") Integer version);

    List<BonusApplication> selectReviewQueue(@Param("status") ApplicationStatus status,
                                             @Param("classIds") List<Long> classIds,
                                             @Param("reviewerId") Long reviewerId);

    List<SubmissionCount> countSubmissions(@Param("periodId") Long periodId, @Param("classIds") List<Long> classIds);

    record SubmissionCount(Long categoryId, String categoryName, ApplicationStatus status, long count) {}
}
