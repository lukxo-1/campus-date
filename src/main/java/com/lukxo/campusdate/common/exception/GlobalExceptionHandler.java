package com.lukxo.campusdate.common.exception;

import com.lukxo.campusdate.common.api.ApiResponse;
import com.lukxo.campusdate.common.api.ErrorCode;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 统一异常响应边界：业务失败返回明确提示，系统失败记录堆栈并隐藏内部细节。
 * 框架异常保留 HTTP 状态和必要响应头，避免错误请求被改写为成功响应。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String VALIDATION_MESSAGE_SEPARATOR = "；";

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ErrorCode errorCode = ErrorCode.fromHttpStatus(status);
        if (status.is5xxServerError()) {
            log.error("框架处理请求时发生系统异常", exception);
        }
        return super.handleExceptionInternal(exception, ApiResponse.failure(errorCode), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return super.handleExceptionInternal(exception,
                ApiResponse.failure(ErrorCode.INVALID_ARGUMENT), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        // 只使用应用定义的校验提示，不回显被拒绝的值；排序去重使响应保持稳定。
        String message = exception.getBindingResult().getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.joining(VALIDATION_MESSAGE_SEPARATOR));
        if (message.isBlank()) {
            message = ErrorCode.INVALID_ARGUMENT.getMessage();
        }
        return super.handleExceptionInternal(exception,
                ApiResponse.failure(ErrorCode.INVALID_ARGUMENT, message), headers, status, request);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
        var errorCode = exception.getErrorCode();
        return ResponseEntity.status(errorCode.getHttpStatus()).body(ApiResponse.failure(errorCode));
    }

    /** 在统一边界记录一次系统堆栈，响应使用固定提示，避免重复日志和内部信息泄漏。 */
    @ExceptionHandler(SystemException.class)
    public ResponseEntity<ApiResponse<Void>> handleSystemException(SystemException exception) {
        log.error("系统技术故障", exception);
        return systemFailure();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception exception) {
        log.error("未预期的系统异常", exception);
        return systemFailure();
    }

    private ResponseEntity<ApiResponse<Void>> systemFailure() {
        return ResponseEntity.status(ErrorCode.SYSTEM_ERROR.getHttpStatus())
                .body(ApiResponse.failure(ErrorCode.SYSTEM_ERROR));
    }
}
