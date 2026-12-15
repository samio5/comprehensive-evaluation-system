package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sam.evaluation.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * Data access for {@code sys_user}. Basic CRUD comes from {@link BaseMapper}.
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
