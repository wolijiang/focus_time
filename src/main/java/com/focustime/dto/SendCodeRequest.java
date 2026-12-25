package com.focustime.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SendCodeRequest {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 254, message = "邮箱过长")
    private String email;

    @NotBlank(message = "场景不能为空")
    @Pattern(regexp = "REGISTER|RESET_PWD", message = "场景只能为 REGISTER 或 RESET_PWD")
    private String scene;
}