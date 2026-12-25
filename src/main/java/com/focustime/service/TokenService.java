package com.focustime.service;

import com.focustime.common.BizException;
import com.focustime.common.ErrorCode;
import com.focustime.dto.LoginResponse;
import com.focustime.dto.UserVO;
import com.focustime.entity.RefreshToken;
import com.focustime.entity.User;
import com.focustime.mapper.RefreshTokenMapper;
import com.focustime.mapper.UserMapper;
import com.focustime.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * Access Token：JWT，无状态、短有效期。
 * Refresh Token：64 位随机 hex，落库存 SHA-256，可吊销、刷新时轮换（rotation）。
 */
@Service
public class TokenService {

    private final JwtUtil jwtUtil;
    private final RefreshTokenMapper refreshTokenMapper;
    private final UserMapper userMapper;
    private final long refreshTtlDays;
    private final SecureRandom random = new SecureRandom();

    public TokenService(JwtUtil jwtUtil,
                        RefreshTokenMapper refreshTokenMapper,
                        UserMapper userMapper,
                        @Value("${app.refresh-ttl-days}") long refreshTtlDays) {
        this.jwtUtil = jwtUtil;
        this.refreshTokenMapper = refreshTokenMapper;
        this.userMapper = userMapper;
        this.refreshTtlDays = refreshTtlDays;
    }

    public LoginResponse issueTokens(User user) {
        String accessToken = jwtUtil.create(user.getId());

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = HexFormat.of().formatHex(bytes);

        RefreshToken record = new RefreshToken();
        record.setUserId(user.getId());
        record.setTokenHash(sha256(refreshToken));
        record.setExpiresAt(LocalDateTime.now().plusDays(refreshTtlDays));
        record.setRevoked(0);
        refreshTokenMapper.insert(record);

        return new LoginResponse(accessToken, refreshToken,
                jwtUtil.getTtlSeconds(), UserVO.from(user));
    }

    /**
     * 刷新：旧 token 作废并签发新的一对。
     * 已作废 token 被再次使用 => 视为泄露，吊销该用户全部 token。
     */
    @Transactional
    public LoginResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokenMapper.findByTokenHash(sha256(refreshToken));
        if (stored == null || stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.REFRESH_INVALID);
        }
        if (stored.getRevoked() == 1) {
            refreshTokenMapper.revokeAllByUserId(stored.getUserId());
            throw new BizException(ErrorCode.REFRESH_INVALID);
        }
        User user = userMapper.selectById(stored.getUserId());
        if (user == null) {
            throw new BizException(ErrorCode.REFRESH_INVALID);
        }
        if (user.getStatus() == 0) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        // 条件吊销防并发刷新：为 0 说明另一个请求已轮换
        if (refreshTokenMapper.revokeById(stored.getId()) == 0) {
            throw new BizException(ErrorCode.REFRESH_INVALID);
        }
        return issueTokens(user);
    }

    public void revokeAll(Long userId) {
        refreshTokenMapper.revokeAllByUserId(userId);
    }

    static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}