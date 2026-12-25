package com.focustime.service;

import com.focustime.common.BizException;
import com.focustime.common.ErrorCode;
import com.focustime.entity.EmailVerificationCode;
import com.focustime.mapper.VerificationCodeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VerificationCodeServiceTest {

    private VerificationCodeMapper mapper;
    private PasswordEncoder encoder;
    private VerificationCodeService service;

    @BeforeEach
    void setUp() {
        mapper = mock(VerificationCodeMapper.class);
        encoder = new BCryptPasswordEncoder(4); // 测试用低 cost，加快执行
        service = new VerificationCodeService(mapper, encoder, 5, 5, 60, 10, 20);
    }

    private EmailVerificationCode record(String plainCode, int attempts, LocalDateTime expiresAt) {
        EmailVerificationCode r = new EmailVerificationCode();
        r.setId(1L);
        r.setEmail("a@b.com");
        r.setScene("REGISTER");
        r.setCodeHash(encoder.encode(plainCode));
        r.setAttempts(attempts);
        r.setExpiresAt(expiresAt);
        r.setUsed(0);
        return r;
    }

    @Test
    void verifySuccessMarksUsed() {
        when(mapper.findLatestUnused("a@b.com", "REGISTER"))
                .thenReturn(record("123456", 0, LocalDateTime.now().plusMinutes(5)));
        when(mapper.markUsed(1L)).thenReturn(1);

        service.verify("a@b.com", "REGISTER", "123456");
        verify(mapper).markUsed(1L);
    }

    @Test
    void wrongCodeIncrementsAttempts() {
        when(mapper.findLatestUnused("a@b.com", "REGISTER"))
                .thenReturn(record("123456", 0, LocalDateTime.now().plusMinutes(5)));

        BizException e = assertThrows(BizException.class,
                () -> service.verify("a@b.com", "REGISTER", "000000"));
        assertEquals(ErrorCode.CODE_INVALID, e.getErrorCode());
        verify(mapper).incrementAttempts(1L);
    }

    @Test
    void expiredCodeIsRejected() {
        when(mapper.findLatestUnused("a@b.com", "REGISTER"))
                .thenReturn(record("123456", 0, LocalDateTime.now().minusSeconds(1)));

        BizException e = assertThrows(BizException.class,
                () -> service.verify("a@b.com", "REGISTER", "123456"));
        assertEquals(ErrorCode.CODE_INVALID, e.getErrorCode());
    }

    @Test
    void tooManyAttemptsIsRejectedEvenWithCorrectCode() {
        when(mapper.findLatestUnused("a@b.com", "REGISTER"))
                .thenReturn(record("123456", 5, LocalDateTime.now().plusMinutes(5)));

        BizException e = assertThrows(BizException.class,
                () -> service.verify("a@b.com", "REGISTER", "123456"));
        assertEquals(ErrorCode.CODE_ATTEMPTS_EXCEEDED, e.getErrorCode());
    }

    @Test
    void concurrentReplayIsRejected() {
        when(mapper.findLatestUnused("a@b.com", "REGISTER"))
                .thenReturn(record("123456", 0, LocalDateTime.now().plusMinutes(5)));
        when(mapper.markUsed(1L)).thenReturn(0); // 已被并发请求核销

        BizException e = assertThrows(BizException.class,
                () -> service.verify("a@b.com", "REGISTER", "123456"));
        assertEquals(ErrorCode.CODE_INVALID, e.getErrorCode());
    }

    @Test
    void resendWithinIntervalIsRejected() {
        when(mapper.countSince(eq("a@b.com"), eq("REGISTER"), any())).thenReturn(1L);

        BizException e = assertThrows(BizException.class,
                () -> service.generate("a@b.com", "REGISTER", "1.2.3.4"));
        assertEquals(ErrorCode.SEND_TOO_FREQUENT, e.getErrorCode());
    }

    @Test
    void dailyLimitIsEnforced() {
        when(mapper.countSince(anyString(), anyString(), any())).thenReturn(0L);
        when(mapper.countByEmailSince(eq("a@b.com"), any())).thenReturn(10L);

        BizException e = assertThrows(BizException.class,
                () -> service.generate("a@b.com", "REGISTER", "1.2.3.4"));
        assertEquals(ErrorCode.SEND_TOO_FREQUENT, e.getErrorCode());
    }

    @Test
    void generateStoresHashNotPlaintext() {
        when(mapper.countSince(anyString(), anyString(), any())).thenReturn(0L);
        when(mapper.countByEmailSince(anyString(), any())).thenReturn(0L);
        when(mapper.countByIpSince(anyString(), any())).thenReturn(0L);

        String code = service.generate("a@b.com", "REGISTER", "1.2.3.4");

        org.mockito.ArgumentCaptor<EmailVerificationCode> captor =
                org.mockito.ArgumentCaptor.forClass(EmailVerificationCode.class);
        verify(mapper).insert(captor.capture());
        EmailVerificationCode saved = captor.getValue();
        org.junit.jupiter.api.Assertions.assertNotEquals(code, saved.getCodeHash());
        org.junit.jupiter.api.Assertions.assertTrue(encoder.matches(code, saved.getCodeHash()));
        org.junit.jupiter.api.Assertions.assertTrue(
                saved.getExpiresAt().isAfter(LocalDateTime.now().plusMinutes(4)));
    }
}