package com.lukxo.campusdate.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

import java.util.Objects;

@Getter
@JsonInclude(JsonInclude.Include.ALWAYS)
public final class ApiResponse<T> {

    private static final String SUCCESS_NOT_ALLOWED = "失败响应不能使用成功错误码";

    private final int code;
    private final String message;
    private final T data;

    private ApiResponse(ErrorCode errorCode, String message, T data) {
        this.code = errorCode.getCode();
        this.message = message;
        this.data = data;
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(ErrorCode.SUCCESS, ErrorCode.SUCCESS.getMessage(), data);
    }

    public static ApiResponse<Void> success() {
        return success(null);
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode) {
        Objects.requireNonNull(errorCode);
        return failure(errorCode, errorCode.getMessage());
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode, String message) {
        Objects.requireNonNull(errorCode);
        Objects.requireNonNull(message);
        if (errorCode == ErrorCode.SUCCESS) {
            throw new IllegalArgumentException(SUCCESS_NOT_ALLOWED);
        }
        return new ApiResponse<>(errorCode, message, null);
    }
}
