package com.focustime.service;

import com.focustime.common.BizException;
import com.focustime.common.ErrorCode;
import com.focustime.dto.LoginRequest;
import com.focustime.dto.LoginResponse;
import com.focustime.dto.RegisterRequest;
import com.focustime.dto.ResetPasswordRequest;
import com.focustime.dto.SendCodeRequest;
import com.focustime.entity.User;
import com.focustime.mapper.UserMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    public static final String SCENE_REGISTER = "REGISTER";
    public static final String SCENE_RESET_PWD = "RESET_PWD";

    private final UserMapper userMapper;
    private final VerificationCodeService codeService;
    private final TokenService tokenService;
    private final EmailService emailService;
    private final LoginAttemptService loginAttemptService;
    private final PasswordEncoder encoder;

    /** 邮箱不存在时也执行一次 BCrypt 比对，抹平耗时差异，防时序侧信道枚举 */
    private String dummyHash;

    @PostConstruct
    void initDummyHash() {
        dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public void sendCode(SendCodeRequest req, String ip) {
        String email = normalizeEmail(req.getEmail());
        String scene = req.getScene();
        User existing = userMapper.findByEmail(email);

        if (SCENE_REGISTER.equals(scene) && existing != null) {
            throw new BizException(ErrorCode.EMAIL_REGISTERED);
        }
        // 重置密码场景：未注册也返回"已发送"，防邮箱枚举（不真正发信）
        if (SCENE_RESET_PWD.equals(scene) && existing == null) {
            return;
        }
        String code = codeService.generate(email, scene, ip);
        emailService.sendCode(email, code, scene);
    }

    @Transactional
    public LoginResponse register(RegisterRequest req) {
        String email = normalizeEmail(req.getEmail());
        codeService.verify(email, SCENE_REGISTER, req.getCode());

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(req.getPassword()));
        String nickname = req.getNickname();
        user.setNickname(nickname != null && !nickname.isBlank()
                ? nickname.trim()
                : email.substring(0, email.indexOf('@')));
        user.setStatus(1);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 唯一索引兜底并发注册；事务回滚，验证码核销一并撤销
            throw new BizException(ErrorCode.EMAIL_REGISTERED);
        }
        return tokenService.issueTokens(user);
    }

    public LoginResponse login(LoginRequest req) {
        String email = normalizeEmail(req.getEmail());
        loginAttemptService.checkBlocked(email);

        User user = userMapper.findByEmail(email);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = encoder.matches(req.getPassword(), hash);
        if (user == null || !matches) {
            loginAttemptService.recordFailure(email);
            throw new BizException(ErrorCode.BAD_CREDENTIALS);
        }
        if (user.getStatus() == 0) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        loginAttemptService.recordSuccess(email);
        userMapper.updateLastLoginAt(user.getId());
        return tokenService.issueTokens(user);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        String email = normalizeEmail(req.getEmail());
        codeService.verify(email, SCENE_RESET_PWD, req.getCode());

        User user = userMapper.findByEmail(email);
        if (user == null) {
            // 与验证码错误同文案，避免暴露邮箱是否注册
            throw new BizException(ErrorCode.CODE_INVALID);
        }
        User update = new User();
        update.setId(user.getId());
        update.setPasswordHash(encoder.encode(req.getNewPassword()));
        userMapper.updateById(update);

        // 改密后强制下线：吊销全部刷新令牌
        tokenService.revokeAll(user.getId());
        loginAttemptService.recordSuccess(email);
    }

    public User currentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}