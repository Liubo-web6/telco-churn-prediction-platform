package com.xm1.churn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm1.churn.entity.Customer;
import org.apache.ibatis.annotations.Mapper;

/**
 * 客户 Mapper：分页列表、按 ID 查询、按条件筛选均由 BaseMapper 提供。
 */
@Mapper
public interface CustomerMapper extends BaseMapper<Customer> {
}
