package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.ScoreRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code score_rule}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface ScoreRuleMapper extends BaseMapper<ScoreRule> {
}
