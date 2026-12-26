package com.xm1.churn.controller;

import com.xm1.churn.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 看板统计接口（P3-5，均需登录 token）：
 * GET /api/dashboard/overview  看板首页一次拿全（汇总数字 + 模型对比 + 特征重要性 + 阈值曲线 + 防泄漏 + 学习曲线 + 预测趋势）
 * GET /api/dashboard/summary   只取汇总数字（客户数、风险分布、预测流失、平均概率、最优模型）
 * GET /api/dashboard/trend     按天统计预测次数
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return dashboardService.overview();
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return dashboardService.summary();
    }

    @GetMapping("/trend")
    public Map<String, Object> trend() {
        return dashboardService.trend();
    }
}
