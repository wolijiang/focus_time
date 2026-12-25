package com.focustime.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 业务错误码，与设计文档 §4.7 对齐。
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    PARAM_INVALID(1001, "参数校验失败", 400),
    BAD_CREDENTIALS(1002, "邮箱或密码错误", 401),
    EMAIL_REGISTERED(1003, "该邮箱已注册", 400),
    CODE_INVALID(1004, "验证码错误或已过期", 400),
    CODE_ATTEMPTS_EXCEEDED(1005, "验证码错误次数过多，请重新获取", 400),
    SEND_TOO_FREQUENT(1006, "发送过于频繁，请稍后再试", 429),
    ACCOUNT_DISABLED(1007, "账号已被禁用", 403),
    LOGIN_LOCKED(1008, "登录失败次数过多，请稍后再试", 429),
    UNAUTHORIZED(2001, "未登录或登录已过期", 401),
    REFRESH_INVALID(2002, "登录状态失效，请重新登录", 401),
    INTERNAL_ERROR(5000, "服务器内部错误", 500);

    private final int code;
    private final String message;
    private final int httpStatus;
}