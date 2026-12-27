package com.lukxo.campusdate.user.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lukxo.campusdate.common.api.ErrorCode;
import com.lukxo.campusdate.common.exception.BusinessException;
import com.lukxo.campusdate.user.mapper.UserMapper;
import com.lukxo.campusdate.user.service.impl.RegistrationServiceImpl;
import com.lukxo.campusdate.user.entity.UserEntity;
import com.lukxo.campusdate.user.dto.UserRegisterDTO;
import java.sql.SQLException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    private RegistrationService service;
    private UserRegisterDTO request;

    @BeforeEach
    void setUp() {
        service = new RegistrationServiceImpl(userMapper, passwordEncoder);
        request = new ObjectMapper().convertValue(Map.of(
                "username", "regtest_mock", "studentNo", "009999",
                "password", "TestPassword123!", "confirmPassword", "TestPassword123!"), UserRegisterDTO.class);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("test-only-hash");
    }

    @ParameterizedTest
    @CsvSource({
            "uk_app_user_username, USERNAME_ALREADY_EXISTS",
            "uk_app_user_student_no, STUDENT_NO_ALREADY_EXISTS",
            "PRIMARY, REGISTRATION_CONFLICT"
    })
    void uniqueIndexConflictBecomesMatchingBusinessError(String index, ErrorCode expected) {
        SQLException cause = new SQLException("Duplicate entry 'synthetic' for key 'app_user." + index + "'", "23000", 1062);
        when(userMapper.insert(any(UserEntity.class))).thenThrow(new DuplicateKeyException("test database conflict", cause));

        assertThatThrownBy(() -> service.register(request)).isInstanceOfSatisfying(BusinessException.class,
                exception -> org.assertj.core.api.Assertions.assertThat(exception.getErrorCode()).isEqualTo(expected));
    }

    @Test
    void unrelatedDatabaseFailureIsNotMisreportedAsDuplicateRegistration() {
        var failure = new DataAccessResourceFailureException("synthetic connection failure");
        when(userMapper.insert(any(UserEntity.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.register(request)).isSameAs(failure);
    }

    @Test
    void unrecognizedSqlErrorIsNotRewrittenAsRegistrationConflict() {
        var cause = new SQLException("synthetic unexpected database error", "HY000", 9999);
        var failure = new DuplicateKeyException("synthetic exception wrapper", cause);
        when(userMapper.insert(any(UserEntity.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.register(request)).isSameAs(failure);
    }

    @Test
    void duplicateWithoutDriverDetailsUsesSafeGenericConflict() {
        when(userMapper.insert(any(UserEntity.class))).thenThrow(new DuplicateKeyException("synthetic duplicate"));

        assertThatThrownBy(() -> service.register(request)).isInstanceOfSatisfying(BusinessException.class,
                exception -> org.assertj.core.api.Assertions.assertThat(exception.getErrorCode())
                        .isEqualTo(ErrorCode.REGISTRATION_CONFLICT));
    }
}
