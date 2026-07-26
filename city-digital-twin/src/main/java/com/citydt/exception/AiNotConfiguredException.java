package com.citydt.exception;

/**
 * AI 未启用或未配置 API Key，应返回 503 而非 400，便于前端走离线兜底。
 */
public class AiNotConfiguredException extends RuntimeException {

    public AiNotConfiguredException(String message) {
        super(message);
    }
}
