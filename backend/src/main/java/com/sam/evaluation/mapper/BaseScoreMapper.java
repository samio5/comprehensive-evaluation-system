package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.BaseScore;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code base_score}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface BaseScoreMapper extends BaseMapper<BaseScore> {
}
