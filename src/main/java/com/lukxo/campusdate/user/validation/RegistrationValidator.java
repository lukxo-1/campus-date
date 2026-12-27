package com.lukxo.campusdate.user.validation;

import com.lukxo.campusdate.user.dto.UserRegisterDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

/** 注册密码组合校验；字段必填和用户名格式由 DTO 上的标准约束负责。 */
public class RegistrationValidator implements ConstraintValidator<ValidRegistration, UserRegisterDTO> {

    private static final String PASSWORD_FIELD = "password";
    private static final String CONFIRM_PASSWORD_FIELD = "confirmPassword";

    @Override
    public boolean isValid(UserRegisterDTO request, ConstraintValidatorContext context) {
        if (request == null) {
            // 空请求交由 HTTP 请求体或字段必填校验处理，本约束只处理有效 DTO 对象。
            return true;
        }
        String password = request.getPassword();
        boolean valid = true;
        context.disableDefaultConstraintViolation();
        if (password != null) {
            if (password.codePoints().allMatch(value -> Character.isWhitespace(value) || Character.isSpaceChar(value))) {
                addViolation(context, PASSWORD_FIELD, RegistrationRules.PASSWORD_REQUIRED);
                valid = false;
            }
            // 按 Unicode 码点统计字符，避免将一个表情的代理项对误算为两个字符。
            if (password.codePointCount(0, password.length()) < RegistrationRules.MIN_PASSWORD_CODE_POINTS) {
                addViolation(context, PASSWORD_FIELD, RegistrationRules.PASSWORD_TOO_SHORT);
                valid = false;
            }
            // BCrypt 上限按字节计算，多字节字符不能只靠 String.length 校验。
            if (password.getBytes(StandardCharsets.UTF_8).length > RegistrationRules.MAX_PASSWORD_BYTES) {
                addViolation(context, PASSWORD_FIELD, RegistrationRules.PASSWORD_TOO_LONG);
                valid = false;
            }
            // 保持原始内容比较，不能 trim 或更改大小写，否则会改变用户实际密码。
            if (request.getConfirmPassword() != null && !password.equals(request.getConfirmPassword())) {
                addViolation(context, CONFIRM_PASSWORD_FIELD, RegistrationRules.PASSWORD_MISMATCH);
                valid = false;
            }
        }
        return valid;
    }

    private void addViolation(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
    }
}
