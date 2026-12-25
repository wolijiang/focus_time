package com.focustime.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {

    private String accessToken;
    private String refreshToken;
    /** Access Token 有效期（秒） */
    private long expiresIn;
    private UserVO user;
}