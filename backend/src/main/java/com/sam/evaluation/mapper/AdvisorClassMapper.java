package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.AdvisorClass;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code advisor_class}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface AdvisorClassMapper extends BaseMapper<AdvisorClass> {
}
