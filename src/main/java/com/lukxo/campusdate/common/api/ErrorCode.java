package com.lukxo.campusdate.common.api;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** 统一错误契约，集中维护业务码、对外提示、HTTP 状态与错误类别。 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    SUCCESS(0, "操作成功", HttpStatus.OK, Category.SUCCESS),
    INVALID_ARGUMENT(40000, "请求参数格式错误", HttpStatus.BAD_REQUEST, Category.REQUEST),
    REQUEST_FAILED(40001, "请求处理失败", HttpStatus.BAD_REQUEST, Category.REQUEST),
    NOT_FOUND(40400, "请求的资源不存在", HttpStatus.NOT_FOUND, Category.REQUEST),
    METHOD_NOT_ALLOWED(40500, "请求方法不受支持", HttpStatus.METHOD_NOT_ALLOWED, Category.REQUEST),
    BUSINESS_CONFLICT(40900, "业务状态冲突", HttpStatus.CONFLICT, Category.BUSINESS),
    USERNAME_ALREADY_EXISTS(40901, "用户名已存在", HttpStatus.CONFLICT, Category.BUSINESS),
    STUDENT_NO_ALREADY_EXISTS(40902, "学号已注册", HttpStatus.CONFLICT, Category.BUSINESS),
    REGISTRATION_CONFLICT(40903, "注册信息已存在", HttpStatus.CONFLICT, Category.BUSINESS),
    UNSUPPORTED_MEDIA_TYPE(41500, "请求内容类型不受支持", HttpStatus.UNSUPPORTED_MEDIA_TYPE, Category.REQUEST),
    SYSTEM_ERROR(50000, "系统繁忙，请稍后重试", HttpStatus.INTERNAL_SERVER_ERROR, Category.SYSTEM);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;
    private final Category category;

    /** 框架异常按 HTTP 类别映射，保留安全提示，不暴露原始异常内容。 */
    public static ErrorCode fromHttpStatus(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return SYSTEM_ERROR;
        }
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        if (knownStatus == null) {
            return REQUEST_FAILED;
        }
        return switch (knownStatus) {
            case BAD_REQUEST -> INVALID_ARGUMENT;
            case NOT_FOUND -> NOT_FOUND;
            case METHOD_NOT_ALLOWED -> METHOD_NOT_ALLOWED;
            case UNSUPPORTED_MEDIA_TYPE -> UNSUPPORTED_MEDIA_TYPE;
            default -> REQUEST_FAILED;
        };
    }

    public enum Category {
        SUCCESS, REQUEST, BUSINESS, SYSTEM
    }
}
