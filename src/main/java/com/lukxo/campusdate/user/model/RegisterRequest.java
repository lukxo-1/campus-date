package com.lukxo.campusdate.user.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.lukxo.campusdate.user.validation.RegistrationRules;
import com.lukxo.campusdate.user.validation.ValidRegistration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@ValidRegistration
public class RegisterRequest {

    @NotBlank(message = RegistrationRules.USERNAME_REQUIRED)
    @Pattern(regexp = RegistrationRules.USERNAME_PATTERN, message = RegistrationRules.USERNAME_INVALID)
    private String username;

    @NotBlank(message = RegistrationRules.STUDENT_NO_REQUIRED)
    @Pattern(regexp = RegistrationRules.STUDENT_NO_PATTERN, message = RegistrationRules.STUDENT_NO_INVALID)
    private String studentNo;

    @NotBlank(message = RegistrationRules.PASSWORD_REQUIRED)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @NotBlank(message = RegistrationRules.CONFIRM_PASSWORD_REQUIRED)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String confirmPassword;
}
