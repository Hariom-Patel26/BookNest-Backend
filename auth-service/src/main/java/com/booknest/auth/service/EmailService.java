package com.booknest.auth.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Sends transactional emails (OTP for password reset).
 *
 * <p>Sending is wrapped in try/catch and logged — a failure to send NEVER
 * propagates back to the caller. The reason is {@link
 * com.booknest.auth.service.AuthService#forgotPassword} returns a generic
 * "if the email is registered, an OTP has been sent" message regardless of
 * outcome (security: don't leak which emails are valid). If we let mail
 * failures throw, that lie becomes a 500 the user can see.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${otp.from-email:no-reply@booknest.local}")
    private String fromEmail;

    @Value("${otp.from-name:BookNest}")
    private String fromName;

    @Value("${otp.expiry-minutes:10}")
    private int expiryMinutes;

    /**
     * Sends a password-reset OTP email.
     *
     * <p>Async so the HTTP request can return immediately (we don't want the
     * response time to depend on Gmail's SMTP latency).
     */
    @Async
    public void sendOtpEmail(String toEmail, String fullName, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, MimeMessageHelper.MULTIPART_MODE_NO, StandardCharsets.UTF_8.name());

            setFromAddress(helper);
            helper.setTo(toEmail);
            helper.setSubject("Your BookNest password reset code");
            helper.setText(buildHtmlBody(fullName, otp), true);   // true = HTML

            mailSender.send(message);
            log.info("OTP email dispatched to {}", toEmail);

        } catch (MessagingException | RuntimeException ex) {
            // Catch RuntimeException too — JavaMail wraps connection failures
            // as MailSendException (a runtime exception).
            log.error("Failed to send OTP email to {}: {}", toEmail, ex.getMessage());
            // Intentionally swallowed — see class javadoc.
        }
    }

    private String buildHtmlBody(String fullName, String otp) {
        String safeName = (fullName == null || fullName.isBlank()) ? "there" : fullName;
        return """
            <!DOCTYPE html>
            <html>
              <body style="margin:0;padding:0;background:#faf8f3;font-family:Arial,Helvetica,sans-serif;color:#1f2937;">
                <div style="max-width:520px;margin:32px auto;background:#ffffff;border-radius:12px;
                            padding:32px;box-shadow:0 4px 16px rgba(15,31,61,.08);">
                  <h1 style="margin:0 0 8px;color:#0f1f3d;font-size:22px;">BookNest</h1>
                  <p style="margin:0 0 24px;color:#6b7280;font-size:13px;">Password reset request</p>

                  <p style="font-size:15px;line-height:1.6;">Hi %s,</p>
                  <p style="font-size:15px;line-height:1.6;">
                    We received a request to reset the password on your BookNest account.
                    Use the code below to set a new password.
                  </p>

                  <div style="background:#fef3d7;border:1px solid #f5bc52;border-radius:8px;
                               padding:18px;margin:24px 0;text-align:center;">
                    <div style="font-size:11px;font-weight:600;color:#d97706;
                                letter-spacing:.12em;text-transform:uppercase;margin-bottom:6px;">
                      Your code
                    </div>
                    <div style="font-family:'Courier New',monospace;font-size:32px;font-weight:700;
                                color:#0f1f3d;letter-spacing:.4em;">%s</div>
                  </div>

                  <p style="font-size:13px;color:#6b7280;line-height:1.6;">
                    This code expires in <strong>%d minutes</strong>. If you didn't request a password reset,
                    you can safely ignore this email — your password will stay the same.
                  </p>
                  <hr style="border:none;border-top:1px solid #e5e7eb;margin:24px 0;" />
                  <p style="font-size:12px;color:#9ca3af;margin:0;">
                    This is an automated message from BookNest. Please do not reply.
                  </p>
                </div>
              </body>
            </html>
            """.formatted(safeName, otp, expiryMinutes);
    }

    private void setFromAddress(MimeMessageHelper helper) throws MessagingException {
        try {
            helper.setFrom(fromEmail, fromName);
        } catch (UnsupportedEncodingException ex) {
            log.warn("Unsupported encoding for email fromName: {}, falling back to just email", fromName);
            helper.setFrom(fromEmail);
        }
    }
}