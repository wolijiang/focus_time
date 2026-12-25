package com.focustime.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class RefreshRequest {

    @NotBlank(message = "refreshToken 不能为空")
    @Pattern(regexp = "^[0-9a-f]{64}$", message = "refreshToken 格式不正确")
    private String refreshToken;
}