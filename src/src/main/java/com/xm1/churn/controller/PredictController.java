package com.xm1.churn.controller;

import com.xm1.churn.security.JwtInterceptor;
import com.xm1.churn.service.PredictService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 预测接口（P3-4，均需登录 token，操作人取自 JWT 中的用户名）：
 * POST /api/predict/single  单条预测，body {"customerID":"0295-PPHDO"}，结果写入 prediction_record（single）
 * POST /api/predict/batch   批量预测，body {"customerIDs":[...]}（不传或为空 = 全部客户），结果写入 prediction_record（batch）
 * GET  /api/predictions     预测记录分页查询，可按 riskLevel、customerID 筛选
 */
@RestController
@RequestMapping("/api")
public class PredictController {

    private final PredictService predictService;

    public PredictController(PredictService predictService) {
        this.predictService = predictService;
    }

    public record SingleRequest(@NotBlank(message = "customerID 不能为空") String customerID) {
    }

    public record BatchRequest(List<String> customerIDs) {
    }

    @PostMapping("/predict/single")
    public Map<String, Object> predictSingle(@Valid @RequestBody SingleRequest req, HttpServletRequest request) {
        return predictService.predictOne(req.customerID(), currentUser(request));
    }

    @PostMapping("/predict/batch")
    public Map<String, Object> predictBatch(@RequestBody(required = false) BatchRequest req, HttpServletRequest request) {
        List<String> ids = req == null ? null : req.customerIDs();
        return predictService.predictBatch(ids, currentUser(request));
    }

    @GetMapping("/predictions")
    public Map<String, Object> predictions(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) String riskLevel,
                                           @RequestParam(required = false) String customerID) {
        return predictService.listRecords(page, size, riskLevel, customerID);
    }

    /** 风险名单：每个客户最新一条预测（去重），按流失概率倒序，可按等级/编号筛选 */
    @GetMapping("/predictions/latest")
    public Map<String, Object> latestPredictions(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) String riskLevel,
                                                 @RequestParam(required = false) String keyword) {
        return predictService.listLatestRecords(page, size, riskLevel, keyword);
    }

    private String currentUser(HttpServletRequest request) {
        Object u = request.getAttribute(JwtInterceptor.ATTR_USERNAME);
        return u == null ? null : String.valueOf(u);
    }
}
