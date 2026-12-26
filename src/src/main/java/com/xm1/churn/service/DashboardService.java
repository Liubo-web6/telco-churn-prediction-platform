package com.xm1.churn.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm1.churn.dto.LatestAggRow;
import com.xm1.churn.dto.RiskLevelCount;
import com.xm1.churn.dto.TrendRow;
import com.xm1.churn.entity.ModelMetric;
import com.xm1.churn.mapper.CustomerMapper;
import com.xm1.churn.mapper.ModelMetricMapper;
import com.xm1.churn.mapper.PredictionRecordMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板统计服务（P3-5）：
 * - 实时统计（数据库）：客户总数、已预测客户数、风险等级分布（每客户取最新预测）、预测流失人数、平均概率、预测趋势
 * - 静态分析结果（classpath:data/insights.json，由 P1 的 09/10 结果整理）：特征重要性、阈值–代价曲线、防泄漏对照、学习曲线、数据集信息
 * - 模型指标（表 model_metric，P3-1 从 results/metrics_*.csv 导入）
 * 所有数字都是真实结果，不在代码里写死。
 */
@Service
public class DashboardService {

    private static final List<String> RISK_ORDER = List.of("高风险", "中风险", "低风险");

    private final CustomerMapper customerMapper;
    private final PredictionRecordMapper recordMapper;
    private final ModelMetricMapper modelMetricMapper;
    private final ObjectMapper objectMapper;
    private volatile Map<String, Object> insightsCache;

    public DashboardService(CustomerMapper customerMapper, PredictionRecordMapper recordMapper,
                            ModelMetricMapper modelMetricMapper, ObjectMapper objectMapper) {
        this.customerMapper = customerMapper;
        this.recordMapper = recordMapper;
        this.modelMetricMapper = modelMetricMapper;
        this.objectMapper = objectMapper;
    }

    /** 看板首页一次拿全：summary + models + 4 组静态图表数据 + trend。 */
    public Map<String, Object> overview() {
        Map<String, Object> ins = loadInsights();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("summary", buildSummary(ins));
        out.put("dataset", ins.get("dataset"));
        out.put("thresholds", ins.get("thresholds"));
        out.put("models", listModels());
        out.put("featureImportance", ins.get("featureImportance"));
        out.put("thresholdCurve", ins.get("thresholdCurve"));
        out.put("leakage", ins.get("leakage"));
        out.put("learningCurve", ins.get("learningCurve"));
        out.put("trend", trendList());
        return out;
    }

    /** 只看数字汇总（指标卡）：不需要图表数据时用。 */
    public Map<String, Object> summary() {
        return buildSummary(loadInsights());
    }

    /** 预测趋势：按天统计预测次数。 */
    public Map<String, Object> trend() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("trend", trendList());
        return out;
    }

    /** 模型指标列表（表 model_metric → 前端统一的 camelCase 字段）。 */
    public List<Map<String, Object>> listModels() {
        List<ModelMetric> rows = modelMetricMapper.selectList(
                Wrappers.<ModelMetric>lambdaQuery().orderByAsc(ModelMetric::getId));
        List<Map<String, Object>> out = new ArrayList<>();
        for (ModelMetric m : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", m.getModelKey());
            item.put("name", m.getModelName());
            item.put("accuracy", m.getAccuracy());
            item.put("precision", m.getPrecisionScore());
            item.put("recall", m.getRecallScore());
            item.put("f1", m.getF1());
            item.put("rocAuc", m.getRocAuc());
            item.put("prAuc", m.getPrAuc());
            item.put("cvAuc", m.getCvRocAucMean());
            item.put("cvStd", m.getCvRocAucStd());
            item.put("cvF1", m.getCvF1Mean());
            item.put("isBest", m.getIsBest() != null && m.getIsBest() == 1);
            out.add(item);
        }
        return out;
    }

    /** 汇总数字：数据库实时统计 + 静态配置（阈值、数据集信息）+ 最优模型指标。 */
    @SuppressWarnings("unchecked")
    private Map<String, Object> buildSummary(Map<String, Object> ins) {
        long customerCount = customerMapper.selectCount(null);

        // 风险等级分布（每客户取最新一次预测），固定按 高 → 中 → 低 输出，没有数据补 0
        Map<String, Long> dist = new LinkedHashMap<>();
        for (String level : RISK_ORDER) {
            dist.put(level, 0L);
        }
        for (RiskLevelCount row : recordMapper.countLatestByRiskLevel()) {
            dist.put(row.getRiskLevel(), row.getCnt() == null ? 0L : row.getCnt());
        }
        List<Map<String, Object>> riskDistribution = new ArrayList<>();
        for (Map.Entry<String, Long> e : dist.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", e.getKey());
            item.put("value", e.getValue());
            riskDistribution.add(item);
        }

        LatestAggRow agg = recordMapper.aggregateLatest();
        long predictedCustomers = agg == null || agg.getCnt() == null ? 0L : agg.getCnt();
        long predictedChurn = agg == null || agg.getChurn() == null ? 0L : agg.getChurn();
        double avgProbability = agg == null || agg.getAvgProb() == null
                ? 0.0
                : agg.getAvgProb().setScale(4, RoundingMode.HALF_UP).doubleValue();

        Map<String, Object> thresholds = ins.get("thresholds") instanceof Map<?, ?> t
                ? (Map<String, Object>) t : Map.of("predict", 0.35, "high", 0.6);

        // 最优模型（is_best=1）
        Map<String, Object> bestModel = null;
        for (Map<String, Object> m : listModels()) {
            if (Boolean.TRUE.equals(m.get("isBest"))) {
                bestModel = m;
                break;
            }
        }

        Map<String, Object> s = new LinkedHashMap<>();
        s.put("customerCount", customerCount);
        s.put("predictedCustomers", predictedCustomers);
        s.put("predictedChurn", predictedChurn);
        s.put("avgProbability", avgProbability);
        s.put("riskDistribution", riskDistribution);
        s.put("thresholds", thresholds);
        s.put("bestModel", bestModel);
        return s;
    }

    private List<Map<String, Object>> trendList() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (TrendRow row : recordMapper.countByDay()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", row.getDay());
            item.put("count", row.getCnt());
            out.add(item);
        }
        return out;
    }

    /** 读取 classpath:data/insights.json（只读一次，缓存在内存）。 */
    private Map<String, Object> loadInsights() {
        Map<String, Object> cache = insightsCache;
        if (cache != null) {
            return cache;
        }
        synchronized (this) {
            if (insightsCache != null) {
                return insightsCache;
            }
            try (InputStream in = new ClassPathResource("data/insights.json").getInputStream()) {
                insightsCache = objectMapper.readValue(in, new TypeReference<LinkedHashMap<String, Object>>() {});
                return insightsCache;
            } catch (IOException e) {
                throw new IllegalStateException("读取 data/insights.json 失败：" + e.getMessage(), e);
            }
        }
    }
}
