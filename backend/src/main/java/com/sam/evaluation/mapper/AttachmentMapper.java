package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.Attachment;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code attachment}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface AttachmentMapper extends BaseMapper<Attachment> {
}
