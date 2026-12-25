package com.focustime.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 254, message = "邮箱过长")
    private String email;

    @NotBlank(message = "密码不能为空")
    @Size(max = 64, message = "密码最长 64 位")
    private String password;
}