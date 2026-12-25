package com.focustime.security;

/**
 * 当前请求的登录用户 ID（ThreadLocal）。
 * 由 AuthInterceptor 写入，afterCompletion 必须清理。
 */
public final class UserContext {

    private static final ThreadLocal<Long> CURRENT_USER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        CURRENT_USER.set(userId);
    }

    public static Long get() {
        return CURRENT_USER.get();
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}