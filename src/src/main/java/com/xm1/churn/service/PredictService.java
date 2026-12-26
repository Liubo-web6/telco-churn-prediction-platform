package com.xm1.churn.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm1.churn.entity.Customer;
import com.xm1.churn.entity.PredictionRecord;
import com.xm1.churn.exception.BizException;
import com.xm1.churn.mapper.CustomerMapper;
import com.xm1.churn.mapper.PredictionRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 预测业务：取客户信息 → 调 P2 模型服务 → 结果落库 prediction_record。
 * 判定阈值与风险等级完全由 P2（即 P1 的 10 号 notebook）给出，这里不另行计算。
 */
@Service
public class PredictService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final TypeReference<List<Map<String, Object>>> LIST_TYPE = new TypeReference<>() {};
    /** 单次批量预测上限（与 P2 的 BATCH_LIMIT 一致） */
    private static final int BATCH_MAX = 5000;

    private final CustomerMapper customerMapper;
    private final PredictionRecordMapper recordMapper;
    private final PredictClient predictClient;
    private final ObjectMapper objectMapper;

    public PredictService(CustomerMapper customerMapper, PredictionRecordMapper recordMapper,
                          PredictClient predictClient, ObjectMapper objectMapper) {
        this.customerMapper = customerMapper;
        this.recordMapper = recordMapper;
        this.predictClient = predictClient;
        this.objectMapper = objectMapper;
    }

    /** 单条预测：按 customerID 取客户 → 调 P2 /predict → 写一条 single 记录。 */
    public Map<String, Object> predictOne(String customerID, String username) {
        if (!StringUtils.hasText(customerID)) {
            throw new BizException(400, "customerID 不能为空");
        }
        Customer customer = customerMapper.selectById(customerID);
        if (customer == null) {
            throw new BizException(404, "客户不存在：" + customerID);
        }
        Map<String, Object> resp = predictClient.predictOne(toFeatures(customer));

        PredictionRecord rec = toRecord(resp, customerID, null, "single", username, LocalDateTime.now());
        recordMapper.insert(rec);

        Map<String, Object> out = toItem(resp, customerID);
        out.put("recordId", rec.getId());
        out.put("createdAt", DTF.format(rec.getCreatedAt()));
        return out;
    }

    /**
     * 批量预测：customerIDs 为空表示全部客户（1409 条）；
     * 调 P2 /predict/batch → 每条写一条 batch 记录（同一 batchId）→ 返回汇总 + 明细。
     */
    @Transactional
    public Map<String, Object> predictBatch(List<String> customerIDs, String username) {
        List<Customer> customers = new ArrayList<>();
        if (customerIDs == null || customerIDs.isEmpty()) {
            customers = customerMapper.selectList(Wrappers.<Customer>lambdaQuery()
                    .orderByAsc(Customer::getCustomerID));
        } else {
            if (customerIDs.size() > BATCH_MAX) {
                throw new BizException(400, "单次最多预测 " + BATCH_MAX + " 个客户");
            }
            Map<String, Customer> found = new LinkedHashMap<>();
            for (Customer c : customerMapper.selectBatchIds(customerIDs)) {
                found.put(c.getCustomerID(), c);
            }
            List<String> missing = new ArrayList<>();
            for (String id : customerIDs) {
                Customer c = found.get(id);
                if (c == null) missing.add(id);
                else customers.add(c);
            }
            if (!missing.isEmpty()) {
                throw new BizException(404, "以下客户不存在：" + missing);
            }
        }
        if (customers.isEmpty()) {
            throw new BizException(400, "没有可预测的客户");
        }

        List<Map<String, Object>> rows = new ArrayList<>(customers.size());
        for (Customer c : customers) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("customerID", c.getCustomerID());
            row.putAll(toFeatures(c));
            rows.add(row);
        }
        Map<String, Object> resp = predictClient.predictBatch(rows);
        List<Map<String, Object>> items = asList(resp.get("items"));
        // P2 批量接口的阈值/模型在顶层，逐条补齐，落库与返回都能取到
        for (Map<String, Object> item : items) {
            item.putIfAbsent("threshold", resp.get("threshold"));
            item.putIfAbsent("model", resp.get("model"));
        }

        String batchId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        for (Map<String, Object> item : items) {
            String cid = item.get("customerID") == null ? null : String.valueOf(item.get("customerID"));
            recordMapper.insert(toRecord(item, cid, batchId, "batch", username, now));
        }

        List<Map<String, Object>> outItems = new ArrayList<>(items.size());
        for (Map<String, Object> item : items) {
            outItems.add(toItem(item, item.get("customerID") == null ? null : String.valueOf(item.get("customerID"))));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("batchId", batchId);
        out.put("summary", resp.get("summary"));
        out.put("threshold", resp.get("threshold"));
        out.put("model", resp.get("model"));
        out.put("count", outItems.size());
        out.put("items", outItems);
        return out;
    }

    /** 预测记录分页查询：可按风险等级、客户编号筛选，按 ID 倒序（最新在前）。 */
    public Map<String, Object> listRecords(int page, int size, String riskLevel, String customerID) {
        Page<PredictionRecord> p = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 200));
        var wrapper = Wrappers.<PredictionRecord>lambdaQuery()
                .eq(StringUtils.hasText(riskLevel), PredictionRecord::getRiskLevel, riskLevel)
                .eq(StringUtils.hasText(customerID), PredictionRecord::getCustomerID, customerID)
                .orderByDesc(PredictionRecord::getId);
        recordMapper.selectPage(p, wrapper);

        List<Map<String, Object>> records = new ArrayList<>();
        for (PredictionRecord r : p.getRecords()) {
            records.add(toRecordMap(r));
        }
        return pageResult(p, records);
    }

    /**
     * 风险名单分页：每个客户只取最新一条预测记录（去重），按流失概率倒序；
     * 支持 riskLevel 精确筛选、keyword 对客户编号模糊搜索。
     */
    public Map<String, Object> listLatestRecords(int page, int size, String riskLevel, String keyword) {
        Page<PredictionRecord> p = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 200));
        recordMapper.pageLatest(p, riskLevel, keyword);
        List<Map<String, Object>> records = new ArrayList<>();
        for (PredictionRecord r : p.getRecords()) {
            records.add(toRecordMap(r));
        }
        return pageResult(p, records);
    }

    private Map<String, Object> pageResult(Page<PredictionRecord> p, List<Map<String, Object>> records) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", p.getTotal());
        out.put("page", p.getCurrent());
        out.put("size", p.getSize());
        out.put("records", records);
        return out;
    }

    /** 预测记录 → 前端驼峰字段（含解析后的 riskFactors 数组）。 */
    private Map<String, Object> toRecordMap(PredictionRecord r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("batchId", r.getBatchId());
        m.put("customerID", r.getCustomerID());
        m.put("churnProbability", r.getChurnProbability() == null ? null : r.getChurnProbability().doubleValue());
        m.put("predictedChurn", r.getPredictedChurn() != null && r.getPredictedChurn() == 1);
        m.put("riskLevel", r.getRiskLevel());
        m.put("riskFactors", parseFactors(r.getRiskFactors()));
        m.put("threshold", r.getThreshold() == null ? null : r.getThreshold().doubleValue());
        m.put("model", r.getModel());
        m.put("predictType", r.getPredictType());
        m.put("createdBy", r.getCreatedBy());
        m.put("createdAt", r.getCreatedAt() == null ? null : DTF.format(r.getCreatedAt()));
        return m;
    }

    // ---------------- 内部工具 ----------------

    /** 把 Customer 转成模型输入的 19 个特征（不含 customerID、actual_churn）。 */
    private Map<String, Object> toFeatures(Customer c) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("gender", c.getGender());
        f.put("SeniorCitizen", c.getSeniorCitizen());
        f.put("Partner", c.getPartner());
        f.put("Dependents", c.getDependents());
        f.put("tenure", c.getTenure());
        f.put("PhoneService", c.getPhoneService());
        f.put("MultipleLines", c.getMultipleLines());
        f.put("InternetService", c.getInternetService());
        f.put("OnlineSecurity", c.getOnlineSecurity());
        f.put("OnlineBackup", c.getOnlineBackup());
        f.put("DeviceProtection", c.getDeviceProtection());
        f.put("TechSupport", c.getTechSupport());
        f.put("StreamingTV", c.getStreamingTV());
        f.put("StreamingMovies", c.getStreamingMovies());
        f.put("Contract", c.getContract());
        f.put("PaperlessBilling", c.getPaperlessBilling());
        f.put("PaymentMethod", c.getPaymentMethod());
        f.put("MonthlyCharges", c.getMonthlyCharges());
        f.put("TotalCharges", c.getTotalCharges());
        return f;
    }

    private PredictionRecord toRecord(Map<String, Object> item, String customerID, String batchId,
                                      String predictType, String username, LocalDateTime now) {
        PredictionRecord rec = new PredictionRecord();
        rec.setBatchId(batchId);
        rec.setCustomerID(customerID);
        double proba = num(item.get("churn_probability"));
        rec.setChurnProbability(BigDecimal.valueOf(proba).setScale(4, RoundingMode.HALF_UP));
        rec.setPredictedChurn(Boolean.TRUE.equals(item.get("predicted_churn")) ? 1 : 0);
        rec.setRiskLevel(String.valueOf(item.get("risk_level")));
        rec.setRiskFactors(writeFactors(item.get("risk_factors")));
        rec.setThreshold(BigDecimal.valueOf(num(item.get("threshold"))).setScale(2, RoundingMode.HALF_UP));
        rec.setModel(item.get("model") == null ? "random_forest" : String.valueOf(item.get("model")));
        rec.setPredictType(predictType);
        rec.setCreatedBy(username);
        rec.setCreatedAt(now);
        return rec;
    }

    /** 统一成前端使用的驼峰字段。 */
    private Map<String, Object> toItem(Map<String, Object> item, String customerID) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("customerID", customerID);
        m.put("churnProbability", num(item.get("churn_probability")));
        m.put("predictedChurn", Boolean.TRUE.equals(item.get("predicted_churn")));
        m.put("riskLevel", item.get("risk_level"));
        m.put("riskFactors", item.get("risk_factors"));
        m.put("threshold", num(item.get("threshold")));
        m.put("model", item.get("model"));
        return m;
    }

    private double num(Object o) {
        return o instanceof Number n ? n.doubleValue() : Double.parseDouble(String.valueOf(o));
    }

    private String writeFactors(Object factors) {
        try {
            return objectMapper.writeValueAsString(factors == null ? List.of() : factors);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<Map<String, Object>> parseFactors(String json) {
        if (!StringUtils.hasText(json)) return List.of();
        try {
            return objectMapper.readValue(json, LIST_TYPE);
        } catch (Exception e) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asList(Object o) {
        if (o instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }
        throw new BizException(502, "模型服务返回格式异常：缺少 items");
    }
}
