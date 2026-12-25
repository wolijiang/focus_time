package com.focustime.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("refresh_token")
public class RefreshToken {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 随机令牌的 SHA-256（hex） */
    private String tokenHash;

    private LocalDateTime expiresAt;

    /** 0=有效 1=已吊销 */
    private Integer revoked;

    private LocalDateTime createdAt;
}