package com.xm1.churn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm1.churn.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统用户 Mapper：BaseMapper 已提供按条件查询、更新等通用方法，无需手写 SQL。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
