package com.focustime.security;

import com.focustime.common.ErrorCode;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Long userId = jwtUtil.parse(header.substring(7));
                UserContext.set(userId);
                return true;
            } catch (JwtException | NumberFormatException ignored) {
                // 无效 / 过期 / 伪造 token，统一走 401
            }
        }
        response.setStatus(ErrorCode.UNAUTHORIZED.getHttpStatus());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":2001,\"message\":\"未登录或登录已过期\",\"data\":null}");
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}