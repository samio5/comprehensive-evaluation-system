package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.EvalPeriod;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code eval_period}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface EvalPeriodMapper extends BaseMapper<EvalPeriod> {
}
