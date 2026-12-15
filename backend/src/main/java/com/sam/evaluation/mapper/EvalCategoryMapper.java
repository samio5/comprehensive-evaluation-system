package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.EvalCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code eval_category}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface EvalCategoryMapper extends BaseMapper<EvalCategory> {
}
