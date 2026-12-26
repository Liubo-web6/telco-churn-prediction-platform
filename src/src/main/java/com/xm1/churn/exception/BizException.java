package com.xm1.churn.exception;

/**
 * 业务异常：携带 HTTP 状态码与提示信息，由全局异常处理器转成 {code, message}。
 */
public class BizException extends RuntimeException {

    private final int status;

    public BizException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
