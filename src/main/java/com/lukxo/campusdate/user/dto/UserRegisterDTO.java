package com.lukxo.campusdate.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.lukxo.campusdate.user.validation.RegistrationRules;
import com.lukxo.campusdate.user.validation.ValidRegistration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 学生注册入参 DTO，仅承接请求和输入校验，不直接用于持久化。
 *
 * <p>不生成包含字段内容的 toString，防止日志意外记录密码。</p>
 */
@Getter
@NoArgsConstructor
@ValidRegistration
public class UserRegisterDTO {

    @NotBlank(message = RegistrationRules.USERNAME_REQUIRED)
    @Pattern(regexp = RegistrationRules.USERNAME_PATTERN, message = RegistrationRules.USERNAME_INVALID)
    private String username;

    @NotBlank(message = RegistrationRules.STUDENT_NO_REQUIRED)
    @Pattern(regexp = RegistrationRules.STUDENT_NO_PATTERN, message = RegistrationRules.STUDENT_NO_INVALID)
    private String studentNo;

    /** 原始密码仅用于编码，WRITE_ONLY 禁止其出现在序列化输出中。 */
    @NotBlank(message = RegistrationRules.PASSWORD_REQUIRED)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    /** 仅用于本次请求的一致性校验，不映射到 Entity，也不保存到数据库。 */
    @NotBlank(message = RegistrationRules.CONFIRM_PASSWORD_REQUIRED)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String confirmPassword;
}
