package com.focustime.common;

import jakarta.servlet.http.HttpServletRequest;

public final class IpUtil {

    private IpUtil() {
    }

    /**
     * 获取客户端 IP。注意：X-Forwarded-For 可被伪造，
     * 生产环境应由可信反向代理覆盖该头后再取值。
     */
    public static String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        String ip;
        if (xff != null && !xff.isBlank()) {
            ip = xff.split(",")[0].trim();
        } else {
            String realIp = request.getHeader("X-Real-IP");
            ip = (realIp != null && !realIp.isBlank()) ? realIp.trim() : request.getRemoteAddr();
        }
        return ip.length() > 45 ? ip.substring(0, 45) : ip;
    }
}