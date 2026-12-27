package com.lukxo.campusdate.user.controller;

import com.lukxo.campusdate.common.api.ApiResponse;
import com.lukxo.campusdate.user.dto.UserRegisterDTO;
import com.lukxo.campusdate.user.vo.UserRegisterVO;
import com.lukxo.campusdate.user.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 学生注册 HTTP 入口；/api 前缀由环境配置统一提供。 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    /** 校验请求 DTO，并将业务层生成的 VO 包装为统一响应。 */
    @PostMapping("/register")
    public ApiResponse<UserRegisterVO> register(@Valid @RequestBody UserRegisterDTO request) {
        return ApiResponse.success(registrationService.register(request));
    }
}
