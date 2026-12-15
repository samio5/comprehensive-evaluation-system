package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.Clazz;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code clazz}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface ClazzMapper extends BaseMapper<Clazz> {
}
