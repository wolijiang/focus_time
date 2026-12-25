package com.focustime.controller;

import com.focustime.common.ApiResponse;
import com.focustime.dto.UserVO;
import com.focustime.security.UserContext;
import com.focustime.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    /** 受保护接口示例：需 Authorization: Bearer <accessToken> */
    @GetMapping("/me")
    public ApiResponse<UserVO> me() {
        return ApiResponse.ok(UserVO.from(authService.currentUser(UserContext.get())));
    }
}