package com.lukxo.campusdate.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lukxo.campusdate.common.api.ErrorCode;
import com.lukxo.campusdate.common.exception.BusinessException;
import com.lukxo.campusdate.user.mapper.UserMapper;
import com.lukxo.campusdate.user.entity.UserEntity;
import com.lukxo.campusdate.user.dto.UserRegisterDTO;
import com.lukxo.campusdate.user.vo.UserRegisterVO;
import java.sql.SQLException;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** 注册用例服务，负责 DTO 到 Entity 的映射、密码编码、持久化及安全 VO 的生成。 */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final int MYSQL_DUPLICATE_KEY_CODE = 1062;
    private static final String USERNAME_UNIQUE_INDEX = "uk_app_user_username";
    private static final String STUDENT_NO_UNIQUE_INDEX = "uk_app_user_student_no";
    private static final Pattern DUPLICATE_INDEX_PATTERN = Pattern.compile("for key ['`](?:[^'`]*\\.)?([^'`]+)['`]$");

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 创建学生账号；调用方应先完成 DTO 的 Bean Validation。
     *
     * @param request 已通过格式和确认密码校验的注册输入
     * @return 不含密码与哈希的注册结果
     * @throws BusinessException 用户名或学号已占用时抛出；数据库唯一索引兜底处理并发竞争
     */
    public UserRegisterVO register(UserRegisterDTO request) {
        // 预查询只改善错误提示，并发唯一性由数据库独立唯一索引保证。
        if (userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery().eq(UserEntity::getUsername, request.getUsername())) > 0) {
            throw new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }
        if (userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery().eq(UserEntity::getStudentNo, request.getStudentNo())) > 0) {
            throw new BusinessException(ErrorCode.STUDENT_NO_ALREADY_EXISTS);
        }
        // 显式选择入库字段，确认密码不进入实体，原始密码编码后才写入实体。
        UserEntity user = new UserEntity();
        user.setUsername(request.getUsername());
        user.setStudentNo(request.getStudentNo());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            throw classifyDuplicate(exception);
        }
        // 独立构造 VO，不把包含 passwordHash 的 Entity 直接交给接口返回。
        return new UserRegisterVO(user.getId().toString(), user.getUsername(), user.getStudentNo());
    }

    /** 仅识别 MySQL 唯一键错误；不把连接异常等系统故障改写为重复注册。 */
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
