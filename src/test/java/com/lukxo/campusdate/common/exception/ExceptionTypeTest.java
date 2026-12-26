package com.lukxo.campusdate.common.exception;

import com.lukxo.campusdate.common.api.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExceptionTypeTest {

    @Test
    void businessExceptionRetainsBusinessCodeAndSafeMessage() {
        BusinessException exception = new BusinessException(ErrorCode.BUSINESS_CONFLICT);

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BUSINESS_CONFLICT);
        assertThat(exception.getMessage()).isEqualTo("业务状态冲突");
    }

    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = "BUSINESS_CONFLICT", mode = EnumSource.Mode.EXCLUDE)
    void businessExceptionRejectsNonBusinessCodes(ErrorCode errorCode) {
        assertThatThrownBy(() -> new BusinessException(errorCode))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void systemExceptionPreservesInternalContextAndCause() {
        IOException cause = new IOException("测试底层连接失败");
        SystemException exception = new SystemException("测试技术边界故障", cause);

        assertThat(exception.getMessage()).isEqualTo("测试技术边界故障");
        assertThat(exception.getCause()).isSameAs(cause);
    }
}
