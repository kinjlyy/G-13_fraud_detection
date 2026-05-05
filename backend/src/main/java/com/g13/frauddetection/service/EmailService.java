package com.g13.frauddetection.service;

import com.g13.frauddetection.dto.RiskResult;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Email service for sending OTP codes and security alert notifications.
 * Uses Thymeleaf HTML templates for professional, branded emails.
 * All sends are @Async so they don't block the login response.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username}")
    private String fromEmail;

    /**
     * Send a 6-digit OTP verification email.
     */
    @Async
    public void sendOtpEmail(String toEmail, String otpCode) {
        try {
            Context context = new Context();
            context.setVariable("otpCode", otpCode);
            context.setVariable("email", toEmail);
            context.setVariable("expiry", "10 minutes");
            context.setVariable("year", LocalDateTime.now().getYear());

            String htmlContent = templateEngine.process("otp-email", context);

            sendHtmlEmail(toEmail,
                    "🔐 Your login verification code",
                    htmlContent);

            log.info("📧 OTP email sent to: {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send OTP email to {}: {}", toEmail, e.getMessage());
        }
    }

    /**
     * Send a security alert email when suspicious login is detected.
     */
    @Async
    public void sendSecurityAlert(String toEmail, RiskResult riskResult) {
        try {
            Context context = new Context();
            context.setVariable("email", toEmail);
            context.setVariable("score", riskResult.getScore());
            context.setVariable("action", riskResult.getAction().name());
            context.setVariable("reasons", riskResult.getReasons());
            context.setVariable("ip", riskResult.getMetadata().get("ip"));
            context.setVariable("country", riskResult.getMetadata().get("country"));
            context.setVariable("city", riskResult.getMetadata().get("city"));
            context.setVariable("device", riskResult.getMetadata().get("device"));
            context.setVariable("browser", riskResult.getMetadata().get("browser"));
            context.setVariable("timestamp",
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss")));
            context.setVariable("year", LocalDateTime.now().getYear());

            String htmlContent = templateEngine.process("security-alert-email", context);

            sendHtmlEmail(toEmail,
                    "🚨 Suspicious login detected on your account",
                    htmlContent);

            log.info("🚨 Security alert email sent to: {} (score: {})", toEmail, riskResult.getScore());

        } catch (Exception e) {
            log.error("Failed to send security alert to {}: {}", toEmail, e.getMessage());
        }
    }

    /**
     * Generate a random 6-digit OTP code.
     */
    public String generateOtp() {
        int otp = 100000 + (int) (Math.random() * 900000);
        return String.valueOf(otp);
    }

    /**
     * Send an HTML email using Spring Mail.
     */
    private void sendHtmlEmail(String to, String subject, String htmlContent)
            throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true); // true = isHtml

        mailSender.send(message);
    }
}
