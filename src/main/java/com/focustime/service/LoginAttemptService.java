package com.focustime.service;

import com.focustime.common.BizException;
import com.focustime.common.ErrorCode;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录防爆破：同邮箱连续失败 5 次锁定 15 分钟。
 * 内存实现，单机够用；多实例部署时换 Redis（INCR + EXPIRE）。
 */
@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 15 * 60_000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    private static class Attempt {
        volatile int count;
        volatile long lockUntil;
    }

    public void checkBlocked(String email) {
        Attempt a = attempts.get(email);
        if (a == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (a.lockUntil > now) {
            throw new BizException(ErrorCode.LOGIN_LOCKED);
        }
        if (a.lockUntil > 0) {
            attempts.remove(email); // 锁定已到期
        }
    }

    public void recordFailure(String email) {
        attempts.compute(email, (k, a) -> {
            long now = System.currentTimeMillis();
            if (a == null || (a.lockUntil > 0 && a.lockUntil <= now)) {
                a = new Attempt();
            }
            a.count++;
            if (a.count >= MAX_ATTEMPTS) {
                a.lockUntil = now + LOCK_MILLIS;
                a.count = 0;
            }
            return a;
        });
    }

    public void recordSuccess(String email) {
        attempts.remove(email);
    }
}