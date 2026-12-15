package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.DeductionRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code deduction_record}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface DeductionRecordMapper extends BaseMapper<DeductionRecord> {
}
