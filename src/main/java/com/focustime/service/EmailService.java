package com.focustime.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailService(JavaMailSender mailSender,
                        @Value("${spring.mail.username}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    /**
     * 异步发送验证码邮件。先落库再发信：发信失败只记日志，
     * 用户可稍后重发（受 60 秒间隔限制）。日志不打印验证码。
     */
    @Async("mailExecutor")
    public void sendCode(String to, String code, String scene) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject("RESET_PWD".equals(scene)
                    ? "【FocusTime】重置密码验证码"
                    : "【FocusTime】邮箱验证码");
            msg.setText("您的验证码是 " + code + "，5 分钟内有效。如非本人操作请忽略本邮件。");
            mailSender.send(msg);
            log.info("验证码邮件已发送, scene={}", scene);
        } catch (MailException e) {
            log.error("验证码邮件发送失败, scene={}, err={}", scene, e.getMessage());
        }
    }
}