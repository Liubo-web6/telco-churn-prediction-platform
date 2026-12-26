package com.xm1.churn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 电信客户流失预测平台 · 业务后端入口。
 * <p>启动后接口前缀为 /api，默认端口 8080。</p>
 */
@SpringBootApplication
public class ChurnApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChurnApplication.class, args);
    }
}
