package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.ReviewRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code review_record}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface ReviewRecordMapper extends BaseMapper<ReviewRecord> {
}
