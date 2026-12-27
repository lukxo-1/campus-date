package com.lukxo.campusdate.user.validation;

import com.lukxo.campusdate.user.model.RegisterRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

public class RegistrationValidator implements ConstraintValidator<ValidRegistration, RegisterRequest> {

    private static final String PASSWORD_FIELD = "password";
    private static final String CONFIRM_PASSWORD_FIELD = "confirmPassword";

    @Override
    public boolean isValid(RegisterRequest request, ConstraintValidatorContext context) {
        if (request == null) {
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
            if (password.codePointCount(0, password.length()) < RegistrationRules.MIN_PASSWORD_CODE_POINTS) {
                addViolation(context, PASSWORD_FIELD, RegistrationRules.PASSWORD_TOO_SHORT);
                valid = false;
            }
            if (password.getBytes(StandardCharsets.UTF_8).length > RegistrationRules.MAX_PASSWORD_BYTES) {
                addViolation(context, PASSWORD_FIELD, RegistrationRules.PASSWORD_TOO_LONG);
                valid = false;
            }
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
