package com.lukxo.campusdate.user.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 学生注册成功的出参 VO，只暴露调用方需要的安全字段。
 */
@Getter
@AllArgsConstructor
public class UserRegisterVO {

    /** 十进制字符串主键，避免 JavaScript 整数精度损失。 */
    private final String userId;

    private final String username;

    /** 保留前导零的学号。 */
    private final String studentNo;
}
