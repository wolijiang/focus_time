package com.focustime.controller;

import com.focustime.common.ApiResponse;
import com.focustime.common.IpUtil;
import com.focustime.dto.LoginRequest;
import com.focustime.dto.LoginResponse;
import com.focustime.dto.RefreshRequest;
import com.focustime.dto.RegisterRequest;
import com.focustime.dto.ResetPasswordRequest;
import com.focustime.dto.SendCodeRequest;
import com.focustime.service.AuthService;
import com.focustime.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final TokenService tokenService;

    /** 发送邮箱验证码 */
    @PostMapping("/email/send-code")
    public ApiResponse<Void> sendCode(@Valid @RequestBody SendCodeRequest req,
                                      HttpServletRequest request) {
        authService.sendCode(req, IpUtil.getClientIp(request));
        return ApiResponse.okMessage("验证码已发送，5 分钟内有效");
    }

    /** 注册（成功即登录，签发双 token） */
    @PostMapping("/register")
    public ApiResponse<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ApiResponse.ok(authService.register(req));
    }

    /** 邮箱密码登录 */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(authService.login(req));
    }

    /** 刷新令牌（旧 refreshToken 作废，轮换签发新的一对） */
    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refresh(@Valid @RequestBody RefreshRequest req) {
        return ApiResponse.ok(tokenService.refresh(req.getRefreshToken()));
    }

    /** 忘记密码：验证码重置 */
    @PostMapping("/password/reset")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ApiResponse.okMessage("密码已重置，请重新登录");
    }
}