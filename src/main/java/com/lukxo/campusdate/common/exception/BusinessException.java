package com.lukxo.campusdate.common.exception;

import com.lukxo.campusdate.common.api.ErrorCode;
import lombok.Getter;

import java.util.Objects;

/** 可预期的业务规则失败，只携带已定义的业务错误码与安全提示。 */
@Getter
public class BusinessException extends RuntimeException {

    private static final String BUSINESS_CODE_REQUIRED = "业务异常必须使用业务类别错误码";

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(Objects.requireNonNull(errorCode).getMessage());
        if (errorCode.getCategory() != ErrorCode.Category.BUSINESS) {
            throw new IllegalArgumentException(BUSINESS_CODE_REQUIRED);
        }
        this.errorCode = errorCode;
    }
}
