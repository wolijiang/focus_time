package com.focustime.service;

import com.focustime.common.BizException;
import com.focustime.common.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptServiceTest {

    @Test
    void locksAfterFiveFailures() {
        LoginAttemptService service = new LoginAttemptService();
        String email = "a@b.com";
        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> service.checkBlocked(email));
            service.recordFailure(email);
        }
        BizException e = assertThrows(BizException.class, () -> service.checkBlocked(email));
        assertEquals(ErrorCode.LOGIN_LOCKED, e.getErrorCode());
    }

    @Test
    void successClearsFailures() {
        LoginAttemptService service = new LoginAttemptService();
        String email = "a@b.com";
        service.recordFailure(email);
        service.recordFailure(email);
        service.recordSuccess(email);
        for (int i = 0; i < 4; i++) {
            service.recordFailure(email);
        }
        assertDoesNotThrow(() -> service.checkBlocked(email));
    }

    @Test
    void differentEmailsAreIndependent() {
        LoginAttemptService service = new LoginAttemptService();
        for (int i = 0; i < 5; i++) {
            service.recordFailure("locked@b.com");
        }
        assertDoesNotThrow(() -> service.checkBlocked("other@b.com"));
    }
}