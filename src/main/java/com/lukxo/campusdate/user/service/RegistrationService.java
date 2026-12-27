package com.lukxo.campusdate.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lukxo.campusdate.common.api.ErrorCode;
import com.lukxo.campusdate.common.exception.BusinessException;
import com.lukxo.campusdate.user.mapper.UserMapper;
import com.lukxo.campusdate.user.model.AppUser;
import com.lukxo.campusdate.user.model.RegisterRequest;
import com.lukxo.campusdate.user.model.RegisteredUser;
import java.sql.SQLException;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final int MYSQL_DUPLICATE_KEY_CODE = 1062;
    private static final String USERNAME_UNIQUE_INDEX = "uk_app_user_username";
    private static final String STUDENT_NO_UNIQUE_INDEX = "uk_app_user_student_no";
    private static final Pattern DUPLICATE_INDEX_PATTERN = Pattern.compile("for key ['`](?:[^'`]*\\.)?([^'`]+)['`]$");

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public RegisteredUser register(RegisterRequest request) {
        // 预查询只改善错误提示，并发唯一性由数据库独立唯一索引保证。
        if (userMapper.selectCount(Wrappers.<AppUser>lambdaQuery().eq(AppUser::getUsername, request.getUsername())) > 0) {
            throw new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }
        if (userMapper.selectCount(Wrappers.<AppUser>lambdaQuery().eq(AppUser::getStudentNo, request.getStudentNo())) > 0) {
            throw new BusinessException(ErrorCode.STUDENT_NO_ALREADY_EXISTS);
        }
        AppUser user = new AppUser();
        user.setUsername(request.getUsername());
        user.setStudentNo(request.getStudentNo());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            throw classifyDuplicate(exception);
        }
        return new RegisteredUser(user.getId().toString(), user.getUsername(), user.getStudentNo());
    }

    private BusinessException classifyDuplicate(DuplicateKeyException exception) {
        // 只读取驱动报告的索引名称，不将原始 SQL、输入或异常消息返回客户端。
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException) {
                if (sqlException.getErrorCode() != MYSQL_DUPLICATE_KEY_CODE) {
                    throw exception;
                }
                String message = sqlException.getMessage();
                if (message != null) {
                    var matcher = DUPLICATE_INDEX_PATTERN.matcher(message);
                    if (matcher.find()) {
                        return switch (matcher.group(1)) {
                            case USERNAME_UNIQUE_INDEX -> new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS);
                            case STUDENT_NO_UNIQUE_INDEX -> new BusinessException(ErrorCode.STUDENT_NO_ALREADY_EXISTS);
                            default -> new BusinessException(ErrorCode.REGISTRATION_CONFLICT);
                        };
                    }
                }
                return new BusinessException(ErrorCode.REGISTRATION_CONFLICT);
            }
        }
        return new BusinessException(ErrorCode.REGISTRATION_CONFLICT);
    }
}
