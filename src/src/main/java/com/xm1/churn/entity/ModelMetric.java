package com.xm1.churn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 模型指标实体，对应表 model_metric：三模型在测试集上的指标（看板「模型对比」数据来源）。
 */
@TableName("model_metric")
public class ModelMetric {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String modelKey;
    private String modelName;
    private BigDecimal accuracy;
    private BigDecimal precisionScore;
    private BigDecimal recallScore;
    private BigDecimal f1;
    private BigDecimal rocAuc;
    private BigDecimal prAuc;
    private BigDecimal cvRocAucMean;
    private BigDecimal cvRocAucStd;
    private BigDecimal cvF1Mean;
    /** 1 = 最终上线模型（随机森林） */
    private Integer isBest;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getModelKey() { return modelKey; }
    public void setModelKey(String modelKey) { this.modelKey = modelKey; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public BigDecimal getAccuracy() { return accuracy; }
    public void setAccuracy(BigDecimal accuracy) { this.accuracy = accuracy; }
    public BigDecimal getPrecisionScore() { return precisionScore; }
    public void setPrecisionScore(BigDecimal precisionScore) { this.precisionScore = precisionScore; }
    public BigDecimal getRecallScore() { return recallScore; }
    public void setRecallScore(BigDecimal recallScore) { this.recallScore = recallScore; }
    public BigDecimal getF1() { return f1; }
    public void setF1(BigDecimal f1) { this.f1 = f1; }
    public BigDecimal getRocAuc() { return rocAuc; }
    public void setRocAuc(BigDecimal rocAuc) { this.rocAuc = rocAuc; }
    public BigDecimal getPrAuc() { return prAuc; }
    public void setPrAuc(BigDecimal prAuc) { this.prAuc = prAuc; }
    public BigDecimal getCvRocAucMean() { return cvRocAucMean; }
    public void setCvRocAucMean(BigDecimal cvRocAucMean) { this.cvRocAucMean = cvRocAucMean; }
    public BigDecimal getCvRocAucStd() { return cvRocAucStd; }
    public void setCvRocAucStd(BigDecimal cvRocAucStd) { this.cvRocAucStd = cvRocAucStd; }
    public BigDecimal getCvF1Mean() { return cvF1Mean; }
    public void setCvF1Mean(BigDecimal cvF1Mean) { this.cvF1Mean = cvF1Mean; }
    public Integer getIsBest() { return isBest; }
    public void setIsBest(Integer isBest) { this.isBest = isBest; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
