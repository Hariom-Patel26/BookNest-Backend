package com.booknest.notification.service;

import com.booknest.notification.entity.Notification;
import com.booknest.notification.exception.NotificationException;
import com.booknest.notification.repository.NotificationRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;

    @Override
    @Transactional
    public Notification sendNotification(int userId, String type, String message) {
        Notification.NotificationType notifType;
        try {
            notifType = Notification.NotificationType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            notifType = Notification.NotificationType.GENERAL;
        }

        Notification notification = Notification.builder()
            .userId(userId)
            .type(notifType)
            .message(message)
            .isRead(false)
            .createdAt(LocalDateTime.now())
            .build();

        Notification saved = notificationRepository.save(notification);
        log.info("Notification sent to userId={}: type={}", userId, type);
        return saved;
    }

    @Override
    @Transactional
    public void markAsRead(int notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new NotificationException.NotificationNotFoundException(
                "Notification not found: " + notificationId));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllRead(int userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndIsRead(userId, false);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
        log.info("All notifications marked read for userId={}", userId);
    }

    @Override
    public List<Notification> getByUser(int userId) {
        return notificationRepository.findByUserId(userId);
    }

    @Override
    public int getUnreadCount(int userId) {
        return notificationRepository.countByUserIdAndIsRead(userId, false);
    }

    @Override
    @Transactional
    public void deleteNotification(int notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new NotificationException.NotificationNotFoundException(
                "Notification not found: " + notificationId);
        }
        notificationRepository.deleteById(notificationId);
    }

    @Override
    public void sendEmailAlert(String toEmail, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setFrom("noreply@booknest.com", "BookNest Bookstore");

            // Simple HTML wrapper with some styling
            String htmlContent = String.format(
                "<html>" +
                "<body style='font-family: Arial, sans-serif; line-height: 1.6; color: #333; max-width: 600px; margin: 0 auto;'>" +
                "  <div style='background-color: #4a90e2; padding: 20px; text-align: center; color: white;'>" +
                "    <h1 style='margin: 0;'>BookNest</h1>" +
                "  </div>" +
                "  <div style='padding: 20px; border: 1px solid #eee; border-top: none;'>" +
                "    <h2>%s</h2>" +
                "    <p>%s</p>" +
                "    <br/>" +
                "    <p>Happy Reading,<br/>The BookNest Team</p>" +
                "  </div>" +
                "  <div style='text-align: center; padding: 10px; font-size: 12px; color: #777;'>" +
                "    &copy; 2024 BookNest Bookstore. All rights reserved." +
                "  </div>" +
                "</body>" +
                "</html>",
                subject, body.replace("\n", "<br/>")
            );

            helper.setText(htmlContent, true);
            
            mailSender.send(message);
            log.info("Branded HTML email sent to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send HTML email to {}: {}", toEmail, e.getMessage());
        }
    }

    @Override
    public List<Notification> getAll() {
        return notificationRepository.findAll();
    }
}
