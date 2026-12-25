package com.focustime.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("email_verification_code")
public class EmailVerificationCode {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String email;

    /** REGISTER / RESET_PWD */
    private String scene;

    private String codeHash;

    private LocalDateTime expiresAt;

    /** 0=未使用 1=已使用 */
    private Integer used;

    private Integer attempts;

    private String ip;

    private LocalDateTime createdAt;
}