package com.lukxo.campusdate.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiResponseTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void successSerializesDataAndContractFields() throws Exception {
        JsonNode actual = mapper.valueToTree(ApiResponse.success(Map.of("name", "示例")));

        assertThat(actual).isEqualTo(mapper.readTree("""
                {"code":0,"message":"操作成功","data":{"name":"示例"}}
                """));
    }

    @Test
    void emptySuccessIncludesExplicitNullData() throws Exception {
        JsonNode actual = mapper.valueToTree(ApiResponse.success());

        assertThat(actual).isEqualTo(mapper.readTree("""
                {"code":0,"message":"操作成功","data":null}
                """));
    }

    @Test
    void failureSerializesDefaultErrorAndNullData() throws Exception {
        JsonNode actual = mapper.valueToTree(ApiResponse.failure(ErrorCode.BUSINESS_CONFLICT));

        assertThat(actual).isEqualTo(mapper.readTree("""
                {"code":40900,"message":"业务状态冲突","data":null}
                """));
    }

    @Test
    void failureAcceptsApplicationDefinedValidationMessage() throws Exception {
        JsonNode actual = mapper.valueToTree(ApiResponse.failure(ErrorCode.INVALID_ARGUMENT, "名称不能为空"));

        assertThat(actual).isEqualTo(mapper.readTree("""
                {"code":40000,"message":"名称不能为空","data":null}
                """));
    }

    @Test
    void failureRejectsSuccessCode() {
        assertThatThrownBy(() -> ApiResponse.failure(ErrorCode.SUCCESS))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullDataIsRetainedWhenMapperGloballyOmitsNulls() {
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

        JsonNode actual = mapper.valueToTree(ApiResponse.success());

        assertThat(actual.has("data")).isTrue();
        assertThat(actual.path("data").isNull()).isTrue();
    }
}
