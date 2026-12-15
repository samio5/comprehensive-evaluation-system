package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.ScoreSummary;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code score_summary}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface ScoreSummaryMapper extends BaseMapper<ScoreSummary> {
}
