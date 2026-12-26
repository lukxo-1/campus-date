package com.lukxo.campusdate.common.api;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatusCode;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeTest {

    @ParameterizedTest
    @CsvSource({
            "499, 40001, 请求处理失败",
            "599, 50000, 系统繁忙，请稍后重试"
    })
    void nonStandardHttpErrorsUseExplicitFallback(int status, int expectedCode, String expectedMessage) {
        ErrorCode errorCode = ErrorCode.fromHttpStatus(HttpStatusCode.valueOf(status));

        assertThat(errorCode.getCode()).isEqualTo(expectedCode);
        assertThat(errorCode.getMessage()).isEqualTo(expectedMessage);
    }
}
