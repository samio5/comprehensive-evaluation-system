package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.BonusApplication;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code bonus_application}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface BonusApplicationMapper extends BaseMapper<BonusApplication> {
}
