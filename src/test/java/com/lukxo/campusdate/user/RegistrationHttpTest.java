package com.lukxo.campusdate.user;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class RegistrationHttpTest {

    private static final String REGISTER_PATH = "/users/register";
    private static final String TEST_PASSWORD = "TestPassword123!";

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ConcurrentLinkedQueue<String> createdUserIds = new ConcurrentLinkedQueue<>();

    @AfterEach
    void removeOnlyAccountsCreatedByThisTest() {
        for (String userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM app_user WHERE id = ?", userId);
        }
    }

    @Test
    void validRegistrationPersistsHashAndReturnsSafeData() {
        Map<String, String> request = newRequest();
        ResponseEntity<JsonNode> response = register(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().path("code").asInt()).isZero();
        assertThat(response.getBody().path("message").asText()).isEqualTo("操作成功");
        JsonNode data = response.getBody().path("data");
        assertThat(data.size()).isEqualTo(3);
        assertThat(data.path("userId").isTextual()).isTrue();
        assertThat(data.path("userId").asText()).matches("[1-9][0-9]*");
        assertThat(data.path("username").asText()).isEqualTo(request.get("username"));
        assertThat(data.path("studentNo").asText()).isEqualTo(request.get("studentNo"));
        assertThat(response.getBody().toString()).doesNotContain("password", "passwordHash", TEST_PASSWORD);

        Map<String, Object> stored = jdbcTemplate.queryForMap(
                "SELECT id, student_no, password_hash, created_at, updated_at FROM app_user WHERE username = ?",
                request.get("username"));
        assertThat(stored.get("id").toString()).isEqualTo(data.path("userId").asText());
        assertThat(stored.get("student_no")).isEqualTo(request.get("studentNo"));
        String hash = stored.get("password_hash").toString();
        assertThat(hash).isNotEqualTo(TEST_PASSWORD);
        assertThat(new BCryptPasswordEncoder().matches(TEST_PASSWORD, hash)).isTrue();
        assertThat(new BCryptPasswordEncoder().matches("IncorrectPassword!", hash)).isFalse();
        assertThat(stored.get("created_at")).isNotNull();
        assertThat(stored.get("updated_at")).isNotNull();
    }

    @Test
    void credentialsAndHashAreNotWrittenToLogs(CapturedOutput output) {
        Map<String, String> request = newRequest();
        assertThat(register(request).getStatusCode()).isEqualTo(HttpStatus.OK);
        String hash = storedHash(request.get("username"));

        assertThat(output.getAll()).doesNotContain(TEST_PASSWORD, hash);
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678", "1234567 ", "😀😀😀😀😀😀😀😀"})
    void validPasswordsAtCharacterBoundariesAreAccepted(String password) {
        Map<String, String> request = newRequest();
        request.put("password", password);
        request.put("confirmPassword", password);

        assertThat(register(request).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(new BCryptPasswordEncoder().matches(password, storedHash(request.get("username")))).isTrue();
    }

    @Test
    void maximumFieldAndPasswordLengthsAreAccepted() {
        Map<String, String> request = newRequest();
        request.put("username", request.get("username") + "abcd");
        request.put("studentNo", request.get("studentNo") + "1234567890");
        request.put("password", "密".repeat(24));
        request.put("confirmPassword", "密".repeat(24));

        assertThat(request.get("username")).hasSize(32);
        assertThat(request.get("studentNo")).hasSize(32);
        assertThat(register(request).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(new BCryptPasswordEncoder().matches(request.get("password"), storedHash(request.get("username")))).isTrue();
    }

    @Test
    void equalPasswordsForDifferentAccountsHaveDifferentHashes() {
        Map<String, String> first = newRequest();
        Map<String, String> second = newRequest();

        assertThat(register(first).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(register(second).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(storedHash(first.get("username"))).isNotEqualTo(storedHash(second.get("username")));
    }

    private String storedHash(String username) {
        return jdbcTemplate.queryForObject("SELECT password_hash FROM app_user WHERE username = ?", String.class, username);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void invalidRegistrationIsRejectedWithoutInsert(String description, Map<String, String> changes) {
        Map<String, String> request = newRequest();
        request.putAll(changes);

        ResponseEntity<JsonNode> response = register(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().path("code").asInt()).isEqualTo(40000);
        assertThat(response.getBody().path("data").isNull()).isTrue();
        assertThat(response.getBody().toString()).doesNotContain(TEST_PASSWORD);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM app_user WHERE student_no = ?",
                Integer.class, request.get("studentNo"))).isZero();
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("用户名缺失", nullField("username")),
                Arguments.of("用户名过短", Map.of("username", "abc")),
                Arguments.of("用户名过长", Map.of("username", "u".repeat(33))),
                Arguments.of("用户名包含空格", Map.of("username", "bad user")),
                Arguments.of("用户名包含中文", Map.of("username", "注册用户")),
                Arguments.of("学号缺失", nullField("studentNo")),
                Arguments.of("学号为空", Map.of("studentNo", "")),
                Arguments.of("学号过长", Map.of("studentNo", "1".repeat(33))),
                Arguments.of("学号包含标点", Map.of("studentNo", "2025-01")),
                Arguments.of("密码缺失", nullField("password")),
                Arguments.of("确认密码缺失", nullField("confirmPassword")),
                Arguments.of("密码过短", Map.of("password", "1234567", "confirmPassword", "1234567")),
                Arguments.of("密码全空白", Map.of("password", " ".repeat(8), "confirmPassword", " ".repeat(8))),
                Arguments.of("密码超过72字节", Map.of("password", "a".repeat(73), "confirmPassword", "a".repeat(73))),
                Arguments.of("多字节密码超过72字节", Map.of("password", "密".repeat(25), "confirmPassword", "密".repeat(25))),
                Arguments.of("补充平面字符不足8个", Map.of("password", "😀".repeat(7), "confirmPassword", "😀".repeat(7))),
                Arguments.of("两次密码不一致", Map.of("confirmPassword", "Different123!")),
                Arguments.of("密码前后空格不自动移除", Map.of("confirmPassword", " " + TEST_PASSWORD))
        );
    }

    private static Map<String, String> nullField(String field) {
        Map<String, String> value = new HashMap<>();
        value.put(field, null);
        return value;
    }

    @ParameterizedTest
    @ValueSource(strings = {"username", "studentNo"})
    void duplicateAccountFieldIsRejectedIgnoringCase(String field) {
        Map<String, String> first = newRequest();
        Map<String, String> second = newRequest();
        assertThat(register(first).getStatusCode()).isEqualTo(HttpStatus.OK);
        second.put(field, first.get(field).toUpperCase(Locale.ROOT));

        ResponseEntity<JsonNode> response = register(second);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().path("code").asInt()).isEqualTo(field.equals("username") ? 40901 : 40902);
        assertThat(response.getBody().path("message").asText())
                .isEqualTo(field.equals("username") ? "用户名已存在" : "学号已注册");
        assertThat(response.getBody().path("data").isNull()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"username", "studentNo"})
    void concurrentDuplicateRegistrationsCreateExactlyOneAccount(String field) throws Exception {
        Map<String, String> first = newRequest();
        Map<String, String> second = newRequest();
        second.put(field, first.get(field));
        CyclicBarrier start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var firstResult = executor.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return register(first);
            });
            var secondResult = executor.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return register(second);
            });
            List<ResponseEntity<JsonNode>> responses = List.of(firstResult.get(15, TimeUnit.SECONDS),
                    secondResult.get(15, TimeUnit.SECONDS));

            assertThat(responses).extracting(ResponseEntity::getStatusCode)
                    .containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
            JsonNode failure = responses.stream().filter(response -> response.getStatusCode() == HttpStatus.CONFLICT)
                    .findFirst().orElseThrow().getBody();
            assertThat(failure.path("code").asInt()).isEqualTo(field.equals("username") ? 40901 : 40902);
            String column = field.equals("username") ? "username" : "student_no";
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM app_user WHERE " + column + " = ?",
                    Integer.class, first.get(field))).isEqualTo(1);
        } finally {
            executor.shutdownNow();
            assertThat(executor.awaitTermination(15, TimeUnit.SECONDS)).isTrue();
        }
    }

    private Map<String, String> newRequest() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String username = "regtest_" + suffix;
        Map<String, String> request = new HashMap<>();
        request.put("username", username);
        request.put("studentNo", "00" + suffix);
        request.put("password", TEST_PASSWORD);
        request.put("confirmPassword", TEST_PASSWORD);
        return request;
    }

    private ResponseEntity<JsonNode> register(Map<String, String> request) {
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(REGISTER_PATH, request, JsonNode.class);
        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            String userId = response.getBody().path("data").path("userId").asText();
            if (userId.matches("[1-9][0-9]*")) {
                createdUserIds.add(userId);
            }
        }
        return response;
    }
}
