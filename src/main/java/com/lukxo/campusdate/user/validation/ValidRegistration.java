package com.lukxo.campusdate.user.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 类型级组合约束，用于密码长度与确认密码等跨字段校验。 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RegistrationValidator.class)
public @interface ValidRegistration {

    String message() default RegistrationRules.REGISTRATION_INVALID;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
