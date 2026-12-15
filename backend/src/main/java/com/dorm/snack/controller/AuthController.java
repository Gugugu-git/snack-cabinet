package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.dto.LoginRequest;
import com.dorm.snack.dto.RegisterRequest;
import com.dorm.snack.entity.User;
import com.dorm.snack.security.LoginUser;
import com.dorm.snack.security.SecurityUtils;
import com.dorm.snack.service.AuthService;
import com.dorm.snack.vo.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@Tag(name = "01 认证", description = "登录、注册与当前用户")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok("登录成功", authService.login(req));
    }

    @Operation(summary = "学生注册")
    @PostMapping("/register")
    public ApiResponse<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ApiResponse.ok("注册成功", authService.register(req));
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public ApiResponse<User> me() {
        LoginUser user = SecurityUtils.current();
        return ApiResponse.ok(authService.load(user.getId()));
    }
}
