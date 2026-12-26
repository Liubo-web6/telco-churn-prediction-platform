package com.xm1.churn.dto;

/**
 * 看板统计行：某个风险等级的客户数（按每个客户最新一次预测去重）。
 */
public class RiskLevelCount {

    private String riskLevel;
    private Long cnt;

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public Long getCnt() { return cnt; }
    public void setCnt(Long cnt) { this.cnt = cnt; }
}
