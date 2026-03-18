package com.example.policy.agent.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.reactive.function.client.WebClientException;

import java.net.ConnectException;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * 全局异常处理 - 针对不同异常场景返回友好提示
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 服务不可用 - 连接被拒绝（如 policy-mcp-server 未启动）
     */
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, Object>> handleResourceAccess(ResourceAccessException e) {
        log.warn("Service unavailable: {}", e.getMessage());
        String message = "服务暂时不可用，请稍后重试";
        if (e.getCause() instanceof ConnectException) {
            message = "无法连接到政策检索服务，请确认 policy-mcp-server 已启动";
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Service Unavailable",
                        "message", message,
                        "hint", "请检查：1) policy-mcp-server (8081) 是否运行 2) 网络连接"
                ));
    }

    /**
     * WebClient 异常
     */
    @ExceptionHandler(WebClientException.class)
    public ResponseEntity<Map<String, Object>> handleWebClientException(WebClientException e) {
        log.warn("WebClient error: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of(
                        "error", "Bad Gateway",
                        "message", "服务调用失败，请稍后重试",
                        "hint", "若问题持续，请检查服务状态"
                ));
    }

    /**
     * 超时异常
     */
    @ExceptionHandler(TimeoutException.class)
    public ResponseEntity<Map<String, Object>> handleTimeout(TimeoutException e) {
        log.warn("Request timeout: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT)
                .body(Map.of(
                        "error", "Request Timeout",
                        "message", "响应超时，请重试",
                        "hint", "若已收到部分内容，可基于已生成部分继续使用"
                ));
    }

    /**
     * 非法参数异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("Invalid parameter: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "error", "Bad Request",
                        "message", e.getMessage(),
                        "hint", "请检查请求参数是否正确"
                ));
    }

    /**
     * 兜底异常处理
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception e) {
        log.error("Policy agent error", e);
        String message = e.getMessage();
        Throwable cause = e.getCause();
        if (cause != null) {
            message = message + " | Caused by: " + cause.getMessage();
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "Internal Server Error",
                        "message", message != null ? message : e.getClass().getName(),
                        "hint", "请检查：1) DEEPSEEK_API_KEY 是否已设置 2) policy-mcp-server 是否运行 3) 网络连接"
                ));
    }
}
