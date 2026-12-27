package com.lukxo.campusdate.user.controller;

import com.lukxo.campusdate.common.api.ApiResponse;
import com.lukxo.campusdate.user.model.RegisterRequest;
import com.lukxo.campusdate.user.model.RegisteredUser;
import com.lukxo.campusdate.user.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping("/register")
    public ApiResponse<RegisteredUser> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(registrationService.register(request));
    }
}
