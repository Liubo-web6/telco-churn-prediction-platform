package com.xm1.churn.dto;

/**
 * 看板统计行：某一天的预测次数（预测趋势）。
 */
public class TrendRow {

    private String day;
    private Long cnt;

    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }
    public Long getCnt() { return cnt; }
    public void setCnt(Long cnt) { this.cnt = cnt; }
}
