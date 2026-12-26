package com.xm1.churn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 预测记录实体，对应表 prediction_record：每次单条 / 批量预测落库一条。
 */
@TableName("prediction_record")
public class PredictionRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** 批量任务号，单条预测为空 */
    private String batchId;
    @TableField("customerID")
    private String customerID;
    private BigDecimal churnProbability;
    /** 1 预测流失 / 0 预测留存 */
    private Integer predictedChurn;
    private String riskLevel;
    /** 风险因素 JSON 数组字符串 */
    private String riskFactors;
    private BigDecimal threshold;
    private String model;
    /** single / batch */
    private String predictType;
    private String createdBy;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }
    public String getCustomerID() { return customerID; }
    public void setCustomerID(String customerID) { this.customerID = customerID; }
    public BigDecimal getChurnProbability() { return churnProbability; }
    public void setChurnProbability(BigDecimal churnProbability) { this.churnProbability = churnProbability; }
    public Integer getPredictedChurn() { return predictedChurn; }
    public void setPredictedChurn(Integer predictedChurn) { this.predictedChurn = predictedChurn; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public String getRiskFactors() { return riskFactors; }
    public void setRiskFactors(String riskFactors) { this.riskFactors = riskFactors; }
    public BigDecimal getThreshold() { return threshold; }
    public void setThreshold(BigDecimal threshold) { this.threshold = threshold; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getPredictType() { return predictType; }
    public void setPredictType(String predictType) { this.predictType = predictType; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
