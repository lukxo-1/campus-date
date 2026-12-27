package com.lukxo.campusdate.common.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lukxo.campusdate.common.api.ApiResponse;
import com.lukxo.campusdate.common.api.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.io.IOException;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ApiFoundationHttpTest.TestEndpoints.class)
class ApiFoundationHttpTest {

    // TestRestTemplate 会自动将应用 context-path 加入相对请求地址。
    private static final String TEST_ROOT = "/test-api-foundation";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void successEndpointReturnsUnifiedResponse() throws Exception {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(TEST_ROOT + "/success", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":0,"message":"操作成功","data":{"name":"示例"}}
                """));
    }

    @Test
    void businessExceptionReturnsConflictAndSafeResponse() throws Exception {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(TEST_ROOT + "/conflict", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40900,"message":"业务状态冲突","data":null}
                """));
    }

    @Test
    void systemExceptionReturnsSafeResponseAndLogsOriginalCause() throws Exception {
        assertSystemFailure("/system", "测试技术边界故障", SystemException.class);
    }

    @Test
    void unexpectedExceptionReturnsSafeResponseAndLogsStackTrace() throws Exception {
        assertSystemFailure("/unexpected", "测试内部敏感细节", IllegalStateException.class);
    }

    @Test
    void validRequestPassesValidation() {
        ResponseEntity<JsonNode> response = postJson("""
                {"name":"示例","alias":"别名"}
                """);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("data").path("name").asText()).isEqualTo("示例");
    }

    @Test
    void invalidFieldReturnsApplicationDefinedMessage() throws Exception {
        ResponseEntity<JsonNode> response = postJson("""
                {"name":"  ","alias":"别名"}
                """);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40000,"message":"名称不能为空","data":null}
                """));
    }

    @Test
    void multipleValidationMessagesAreDistinctAndSorted() throws Exception {
        ResponseEntity<JsonNode> response = postJson("""
                {"name":"","alias":""}
                """);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40000,"message":"名称不能为空；名称长度必须为2至20个字符","data":null}
                """));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"{", "{\"name\":{\"internal\":\"敏感原始值\"},\"alias\":\"别名\"}"})
    void unreadableRequestReturnsFixedSafeMessage(String body) throws Exception {
        ResponseEntity<JsonNode> response = postJson(body);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40000,"message":"请求参数格式错误","data":null}
                """));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/not-defined", "/actuator/env"})
    void missingPathsReturnUnifiedNotFound(String path) throws Exception {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(path, JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40400,"message":"请求的资源不存在","data":null}
                """));
    }

    @Test
    void unsupportedMethodPreservesAllowHeader() throws Exception {
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(TEST_ROOT + "/success", null, JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getHeaders().getAllow()).contains(HttpMethod.GET);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40500,"message":"请求方法不受支持","data":null}
                """));
    }

    @Test
    void unsupportedContentTypePreservesAcceptHeader() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(TEST_ROOT + "/validate",
                new HttpEntity<>("测试不支持的内容类型", headers), JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(response.getHeaders().getAccept()).contains(MediaType.APPLICATION_JSON);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":41500,"message":"请求内容类型不受支持","data":null}
                """));
    }

    @Test
    void otherFrameworkClientErrorPreservesStatusAndUsesSafeFallback() throws Exception {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(TEST_ROOT + "/unprocessable", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":40001,"message":"请求处理失败","data":null}
                """));
    }

    @Test
    void frameworkServerErrorPreservesStatusAndUsesSafeSystemResponse() throws Exception {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(TEST_ROOT + "/unavailable", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                {"code":50000,"message":"系统繁忙，请稍后重试","data":null}
                """));
    }

    @Test
    void healthEndpointRetainsOriginalProtocol() throws Exception {
        URI address = URI.create("http://localhost:" + port + "/api/actuator/health");
        ResponseEntity<JsonNode> response = restTemplate.getForEntity(address, JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(mapper.readTree("{\"status\":\"UP\"}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/test-api-foundation/success", "/api/api/test-api-foundation/success", "/actuator/health"})
    void businessEndpointIsNotAvailableWithoutPrefixOrWithDuplicatePrefix(String path) {
        URI address = URI.create("http://localhost:" + port + path);
        ResponseEntity<String> response = restTemplate.getForEntity(address, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<JsonNode> postJson(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return restTemplate.postForEntity(TEST_ROOT + "/validate", new HttpEntity<>(body, headers), JsonNode.class);
    }

    private void assertSystemFailure(String path, String internalMessage, Class<?> exceptionType) throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            ResponseEntity<JsonNode> response = restTemplate.getForEntity(TEST_ROOT + path, JsonNode.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getBody()).isEqualTo(mapper.readTree("""
                    {"code":50000,"message":"系统繁忙，请稍后重试","data":null}
                    """));
            assertThat(response.getBody().toString()).doesNotContain(internalMessage, "底层连接失败");
            var errors = appender.list.stream().filter(event -> event.getLevel() == Level.ERROR).toList();
            assertThat(errors).hasSize(1);
            var throwable = errors.get(0).getThrowableProxy();
            assertThat(throwable).isNotNull();
            assertThat(throwable.getClassName()).isEqualTo(exceptionType.getName());
            assertThat(throwable.getMessage()).isEqualTo(internalMessage);
            if (exceptionType == SystemException.class) {
                assertThat(throwable.getCause().getMessage()).isEqualTo("底层连接失败");
            }
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    @RequestMapping(TEST_ROOT)
    static class TestEndpoints {

        @PostMapping(value = "/validate", consumes = MediaType.APPLICATION_JSON_VALUE)
        ApiResponse<ValidationRequest> validate(@Valid @RequestBody ValidationRequest request) {
            return ApiResponse.success(request);
        }

        @GetMapping("/success")
        ApiResponse<Map<String, String>> success() {
            return ApiResponse.success(Map.of("name", "示例"));
        }

        @GetMapping("/conflict")
        ApiResponse<Void> conflict() {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT);
        }

        @GetMapping("/system")
        ApiResponse<Void> system() {
            throw new SystemException("测试技术边界故障", new IOException("底层连接失败"));
        }

        @GetMapping("/unexpected")
        ApiResponse<Void> unexpected() {
            throw new IllegalStateException("测试内部敏感细节");
        }

        @GetMapping("/unprocessable")
        ApiResponse<Void> unprocessable() {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "测试内部框架细节");
        }

        @GetMapping("/unavailable")
        ApiResponse<Void> unavailable() {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "测试内部基础设施故障");
        }
    }

    @Getter
    @NoArgsConstructor
    static class ValidationRequest {
        private static final String NAME_REQUIRED = "名称不能为空";
        private static final String NAME_LENGTH_INVALID = "名称长度必须为2至20个字符";
        private static final int NAME_MIN_LENGTH = 2;
        private static final int NAME_MAX_LENGTH = 20;

        @NotBlank(message = NAME_REQUIRED)
        @Size(min = NAME_MIN_LENGTH, max = NAME_MAX_LENGTH, message = NAME_LENGTH_INVALID)
        private String name;

        @NotBlank(message = NAME_REQUIRED)
        private String alias;
    }
}
