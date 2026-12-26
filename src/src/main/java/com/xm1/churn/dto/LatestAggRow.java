package com.xm1.churn.dto;

import java.math.BigDecimal;

/**
 * 看板统计行：按每个客户最新一次预测汇总的客户数、预测流失人数、平均流失概率。
 */
public class LatestAggRow {

    private Long cnt;
    private Long churn;
    private BigDecimal avgProb;

    public Long getCnt() { return cnt; }
    public void setCnt(Long cnt) { this.cnt = cnt; }
    public Long getChurn() { return churn; }
    public void setChurn(Long churn) { this.churn = churn; }
    public BigDecimal getAvgProb() { return avgProb; }
    public void setAvgProb(BigDecimal avgProb) { this.avgProb = avgProb; }
}
