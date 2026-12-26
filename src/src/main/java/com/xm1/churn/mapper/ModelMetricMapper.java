package com.xm1.churn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm1.churn.entity.ModelMetric;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模型指标 Mapper（表 model_metric，3 行固定数据）。
 */
@Mapper
public interface ModelMetricMapper extends BaseMapper<ModelMetric> {
}
