package com.focustime.task;

import com.focustime.mapper.VerificationCodeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每天凌晨 3:30 清理过期超过 1 天的验证码记录。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CodeCleanupTask {

    private final VerificationCodeMapper codeMapper;

    @Scheduled(cron = "0 30 3 * * ?")
    public void cleanExpiredCodes() {
        int deleted = codeMapper.deleteExpired();
        if (deleted > 0) {
            log.info("清理过期验证码 {} 条", deleted);
        }
    }
}