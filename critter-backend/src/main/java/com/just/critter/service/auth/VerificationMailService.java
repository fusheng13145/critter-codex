package com.just.critter.service.auth;

import com.just.critter.config.CritterProperties;
import com.just.critter.support.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * 注册/找回密码验证码邮件。
 * 账号与授权码从环境变量注入（spring.mail.username/password），不写进仓库；
 * 未配置完整时明确失败，避免“页面说已发送、实际没发”的假象。
 */
@Service
public class VerificationMailService {

    private static final Logger log = LoggerFactory.getLogger(VerificationMailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final CritterProperties properties;
    private final String host;
    private final String username;
    private final String password;

    public VerificationMailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                                   CritterProperties properties,
                                   @Value("${spring.mail.host:}") String host,
                                   @Value("${spring.mail.username:}") String username,
                                   @Value("${spring.mail.password:}") String password) {
        this.mailSenderProvider = mailSenderProvider;
        this.properties = properties;
        this.host = host == null ? "" : host.trim();
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password.trim();
    }

    public void sendRegisterCode(String email, String code) {
        send(email, code, "注册");
    }

    public void sendResetCode(String email, String code) {
        send(email, code, "找回密码");
    }

    private void send(String email, String code, String scene) {
        if (!properties.getRegister().isMailEnabled()) {
            if (properties.getRegister().isExposeVerificationCode()) {
                // 仅限测试/纯演示：不回显到前端时，至少在后端日志留一条可查记录。
                log.warn("邮件通道未启用，{}验证码未发送，邮箱={}", scene, mask(email));
                return;
            }
            throw mailFailure("邮件通道未启用，请联系管理员配置邮箱");
        }
        if (host.isBlank() || username.isBlank() || password.isBlank()) {
            throw mailFailure("邮件通道未配置，请联系管理员检查 SMTP 账号与授权码");
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw mailFailure("邮件通道未启用，请联系管理员配置 SMTP");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(username);
        message.setTo(email);
        message.setSubject("【青檐万灵册】" + scene + "验证码");
        message.setText("你的" + scene + "验证码是：" + code + "，5 分钟内有效。\n"
                + "如非本人操作，请忽略本邮件。\n\n青檐万灵册 · 校园生物档案与救助平台");
        try {
            mailSender.send(message);
            log.info("{}验证码邮件已发送，邮箱={}", scene, mask(email));
        } catch (MailException ex) {
            log.error("{}验证码邮件发送失败，邮箱={}", scene, mask(email), ex);
            throw mailFailure("验证码邮件发送失败，请稍后重试");
        }
    }

    private BusinessException mailFailure(String message) {
        return new BusinessException(50001, message);
    }

    private String mask(String email) {
        if (email == null || email.isBlank()) {
            return "***";
        }
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(Math.max(at, 0));
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
