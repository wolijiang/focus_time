package com.focustime.service;

import com.focustime.common.BizException;
import com.focustime.common.ErrorCode;
import com.focustime.entity.EmailVerificationCode;
import com.focustime.mapper.VerificationCodeMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * 验证码：生成（含频控）与校验。明文验证码只在 generate 返回值中出现一瞬，
 * 落库一律存 BCrypt 哈希。
 */
@Service
public class VerificationCodeService {

    private final VerificationCodeMapper codeMapper;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    private final int ttlMinutes;
    private final int maxAttempts;
    private final int sendIntervalSeconds;
    private final int dailyLimit;
    private final int ipHourlyLimit;

    public VerificationCodeService(VerificationCodeMapper codeMapper,
                                   PasswordEncoder encoder,
                                   @Value("${app.code.ttl-minutes}") int ttlMinutes,
                                   @Value("${app.code.max-attempts}") int maxAttempts,
                                   @Value("${app.code.send-interval-seconds}") int sendIntervalSeconds,
                                   @Value("${app.code.daily-limit}") int dailyLimit,
                                   @Value("${app.code.ip-hourly-limit}") int ipHourlyLimit) {
        this.codeMapper = codeMapper;
        this.encoder = encoder;
        this.ttlMinutes = ttlMinutes;
        this.maxAttempts = maxAttempts;
        this.sendIntervalSeconds = sendIntervalSeconds;
        this.dailyLimit = dailyLimit;
        this.ipHourlyLimit = ipHourlyLimit;
    }

    /**
     * 频控通过后生成验证码并落库，返回明文供发邮件使用。
     */
    public String generate(String email, String scene, String ip) {
        LocalDateTime now = LocalDateTime.now();
        // 1. 同邮箱同场景 60 秒间隔
        if (codeMapper.countSince(email, scene, now.minusSeconds(sendIntervalSeconds)) > 0) {
            throw new BizException(ErrorCode.SEND_TOO_FREQUENT);
        }
        // 2. 同邮箱每日上限
        if (codeMapper.countByEmailSince(email, now.minusDays(1)) >= dailyLimit) {
            throw new BizException(ErrorCode.SEND_TOO_FREQUENT, "今日发送次数已达上限，请明天再试");
        }
        // 3. 同 IP 每小时上限
        if (ip != null && codeMapper.countByIpSince(ip, now.minusHours(1)) >= ipHourlyLimit) {
            throw new BizException(ErrorCode.SEND_TOO_FREQUENT, "当前网络发送次数过多，请稍后再试");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        EmailVerificationCode record = new EmailVerificationCode();
        record.setEmail(email);
        record.setScene(scene);
        record.setCodeHash(encoder.encode(code));
        record.setExpiresAt(now.plusMinutes(ttlMinutes));
        record.setUsed(0);
        record.setAttempts(0);
        record.setIp(ip);
        codeMapper.insert(record);
        return code;
    }

    /**
     * 校验最新一条未使用验证码；失败累加错误次数，成功则条件更新核销（防并发重放）。
     */
    public void verify(String email, String scene, String code) {
        EmailVerificationCode latest = codeMapper.findLatestUnused(email, scene);
        if (latest == null || latest.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.CODE_INVALID);
        }
        if (latest.getAttempts() >= maxAttempts) {
            throw new BizException(ErrorCode.CODE_ATTEMPTS_EXCEEDED);
        }
        if (!encoder.matches(code, latest.getCodeHash())) {
            codeMapper.incrementAttempts(latest.getId());
            throw new BizException(ErrorCode.CODE_INVALID);
        }
        // 影响行数为 0 说明已被并发请求核销
        if (codeMapper.markUsed(latest.getId()) == 0) {
            throw new BizException(ErrorCode.CODE_INVALID);
        }
    }
}