package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.entity.BonusApplication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Data access for {@code bonus_application}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface BonusApplicationMapper extends BaseMapper<BonusApplication> {

    List<BonusApplication> selectReviewQueue(@Param("status") ApplicationStatus status,
                                             @Param("classIds") List<Long> classIds,
                                             @Param("reviewerId") Long reviewerId);
}
