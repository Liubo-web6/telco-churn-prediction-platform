package com.xm1.churn.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm1.churn.exception.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * P2 模型服务（FastAPI，默认 http://127.0.0.1:8000）的 HTTP 客户端。
 * 单条 → POST /predict；批量 → POST /predict/batch（multipart 上传 CSV）。
 */
@Component
public class PredictClient {

    /** RestClient 的 body(...) 需要 Spring 的 ParameterizedTypeReference（JSON 解析仍用 Jackson） */
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {};
    private static final TypeReference<Map<String, Object>> JACKSON_MAP = new TypeReference<>() {};

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public PredictClient(@Value("${app.predict.base-url}") String baseUrl, ObjectMapper objectMapper) {
        this.baseUrl = baseUrl;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(120_000); // 1409 行批量预测约需数秒，留足余量
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /** 单条预测：features 为 19 个特征字段（键名与训练数据一致）。 */
    public Map<String, Object> predictOne(Map<String, Object> features) {
        try {
            return restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(features)
                    .retrieve()
                    .body(MAP_TYPE);
        } catch (RestClientResponseException e) {
            throw new BizException(502, "模型服务返回错误：" + detailOf(e.getResponseBodyAsString()));
        } catch (ResourceAccessException e) {
            throw new BizException(503, "模型服务未启动或无法连接（" + baseUrl + "），请先启动 P2 模型服务");
        }
    }

    /**
     * 批量预测：rows 每行含 customerID + 19 个特征字段。
     * 转成 CSV 后以表单字段 file 上传给 P2 的 /predict/batch。
     */
    public Map<String, Object> predictBatch(List<Map<String, Object>> rows) {
        byte[] csv = buildCsv(rows).getBytes(StandardCharsets.UTF_8);
        ByteArrayResource file = new ByteArrayResource(csv) {
            @Override
            public String getFilename() {
                return "batch.csv";
            }
        };
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", file);
        try {
            return restClient.post()
                    .uri("/predict/batch")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(MAP_TYPE);
        } catch (RestClientResponseException e) {
            throw new BizException(502, "模型服务返回错误：" + detailOf(e.getResponseBodyAsString()));
        } catch (ResourceAccessException e) {
            throw new BizException(503, "模型服务未启动或无法连接（" + baseUrl + "），请先启动 P2 模型服务");
        }
    }

    /** 列顺序：customerID + 19 个特征列（与训练数据一致）。 */
    public static final List<String> CSV_COLUMNS = List.of(
            "customerID", "gender", "SeniorCitizen", "Partner", "Dependents", "tenure",
            "PhoneService", "MultipleLines", "InternetService", "OnlineSecurity", "OnlineBackup",
            "DeviceProtection", "TechSupport", "StreamingTV", "StreamingMovies", "Contract",
            "PaperlessBilling", "PaymentMethod", "MonthlyCharges", "TotalCharges");

    private static String buildCsv(List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder(String.join(",", CSV_COLUMNS)).append('\n');
        for (Map<String, Object> row : rows) {
            for (int i = 0; i < CSV_COLUMNS.size(); i++) {
                if (i > 0) sb.append(',');
                Object v = row.get(CSV_COLUMNS.get(i));
                sb.append(v == null ? "" : escape(String.valueOf(v)));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String escape(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /** 从 P2 的错误响应 {"detail":"..."} 里取出可读信息。 */
    private String detailOf(String body) {
        try {
            Map<String, Object> m = objectMapper.readValue(body, JACKSON_MAP);
            Object d = m.get("detail");
            return d == null ? body : String.valueOf(d);
        } catch (Exception ignored) {
            return body;
        }
    }
}
