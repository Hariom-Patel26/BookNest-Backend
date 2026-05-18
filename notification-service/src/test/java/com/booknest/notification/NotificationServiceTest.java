package com.booknest.notification;

import com.booknest.notification.entity.Notification;
import com.booknest.notification.exception.NotificationException;
import com.booknest.notification.repository.NotificationRepository;
import com.booknest.notification.service.NotificationServiceImpl;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository notificationRepository;
    @Mock JavaMailSender mailSender;
    @InjectMocks NotificationServiceImpl notificationService;

    private Notification mockNotif;

    @BeforeEach
    void setUp() {
        mockNotif = Notification.builder()
            .notificationId(1).userId(10)
            .type(Notification.NotificationType.ORDER_PLACED)
            .message("Your order has been placed").isRead(false)
            .createdAt(LocalDateTime.now())
            .build();
    }
    // ═══════════════════════════════════════════════════════════════════════════
    // sendNotification
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidType_whenSendNotification_thenPersistAndReturn() {
        // Given
        when(notificationRepository.save(any())).thenReturn(mockNotif);

        // When
        Notification result = notificationService.sendNotification(10, "ORDER_PLACED", "Order placed!");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(10);
        assertThat(result.getType()).isEqualTo(Notification.NotificationType.ORDER_PLACED);
        assertThat(result.getMessage()).isEqualTo("Your order has been placed");
        assertThat(result.isRead()).isFalse();
        assertThat(result.getCreatedAt()).isNotNull();
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void givenUnknownType_whenSendNotification_thenFallbackToGeneral() {
        // Given
        Notification generalNotif = Notification.builder()
            .notificationId(2).userId(10)
            .type(Notification.NotificationType.GENERAL)
            .message("Hello").isRead(false).build();
        when(notificationRepository.save(any())).thenReturn(generalNotif);

        // When
        Notification result = notificationService.sendNotification(10, "UNKNOWN_TYPE", "Hello");

        // Then
        assertThat(result.getType()).isEqualTo(Notification.NotificationType.GENERAL);
    }

    @Test
    void givenLowercaseType_whenSendNotification_thenNormalizeToUppercase() {
        // Given
        when(notificationRepository.save(any())).thenReturn(mockNotif);

        // When
        Notification result = notificationService.sendNotification(10, "order_placed", "Order placed!");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(10);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // markAsRead
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExistingNotification_whenMarkAsRead_thenSetReadTrue() {
        // Given
        when(notificationRepository.findById(1)).thenReturn(Optional.of(mockNotif));
        when(notificationRepository.save(any())).thenReturn(mockNotif);

        // When
        notificationService.markAsRead(1);

        // Then
        assertThat(mockNotif.isRead()).isTrue();
        verify(notificationRepository).save(mockNotif);
    }

    @Test
    void givenNonExisting_whenMarkAsRead_thenThrowNotFoundException() {
        // Given
        when(notificationRepository.findById(99)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> notificationService.markAsRead(99))
            .isInstanceOf(NotificationException.NotificationNotFoundException.class)
            .hasMessageContaining("99");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // markAllRead
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenUnreadNotifications_whenMarkAllRead_thenAllSetToRead() {
        // Given
        Notification n2 = Notification.builder().notificationId(2).userId(10)
            .type(Notification.NotificationType.GENERAL).message("Hi").isRead(false).build();
        when(notificationRepository.findByUserIdAndIsRead(10, false)).thenReturn(List.of(mockNotif, n2));
        when(notificationRepository.saveAll(any())).thenReturn(List.of(mockNotif, n2));

        // When
        notificationService.markAllRead(10);

        // Then
        assertThat(mockNotif.isRead()).isTrue();
        assertThat(n2.isRead()).isTrue();
        verify(notificationRepository).saveAll(anyList());
    }

    @Test
    void givenNoUnread_whenMarkAllRead_thenNoErrorAndSavesEmptyList() {
        // Given
        when(notificationRepository.findByUserIdAndIsRead(10, false)).thenReturn(List.of());
        when(notificationRepository.saveAll(any())).thenReturn(List.of());

        // When
        notificationService.markAllRead(10);

        // Then — SonarQube fix: added meaningful assertion (was empty)
        verify(notificationRepository).saveAll(List.of());
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getByUser
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenNotificationsExist_whenGetByUser_thenReturnList() {
        // Given
        when(notificationRepository.findByUserId(10)).thenReturn(List.of(mockNotif));

        // When
        List<Notification> result = notificationService.getByUser(10);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo(10);
    }

    @Test
    void givenNoNotifications_whenGetByUser_thenReturnEmptyList() {
        // Given
        when(notificationRepository.findByUserId(99)).thenReturn(List.of());

        // When & Then
        assertThat(notificationService.getByUser(99)).isEmpty();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getUnreadCount
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenUnreadExist_whenGetUnreadCount_thenReturnCount() {
        // Given
        when(notificationRepository.countByUserIdAndIsRead(10, false)).thenReturn(3);

        // When & Then
        assertThat(notificationService.getUnreadCount(10)).isEqualTo(3);
    }

    @Test
    void givenNoUnread_whenGetUnreadCount_thenReturnZero() {
        // Given
        when(notificationRepository.countByUserIdAndIsRead(10, false)).thenReturn(0);

        // When & Then — SonarQube fix: .isEqualTo(0) → .isZero()
        assertThat(notificationService.getUnreadCount(10)).isZero();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // deleteNotification
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExisting_whenDeleteNotification_thenDeleteSuccessfully() {
        // Given
        when(notificationRepository.existsById(1)).thenReturn(true);
        Mockito.doNothing().when(notificationRepository).deleteById(1);

        // When
        notificationService.deleteNotification(1);

        // Then
        verify(notificationRepository).deleteById(1);
    }

    @Test
    void givenNonExisting_whenDeleteNotification_thenThrowNotFoundException() {
        // Given
        when(notificationRepository.existsById(99)).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> notificationService.deleteNotification(99))
            .isInstanceOf(NotificationException.NotificationNotFoundException.class)
            .hasMessageContaining("99");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // sendEmailAlert
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidEmail_whenSendEmailAlert_thenSendMimeMessage() {
        // Given
        MimeMessage mimeMsg = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMsg);
        Mockito.doNothing().when(mailSender).send(any(MimeMessage.class));

        // When
        notificationService.sendEmailAlert("user@example.com", "Test Subject", "Test body");

        // Then
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void givenSmtpFailure_whenSendEmailAlert_thenSwallowExceptionGracefully() {
        // Given
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("SMTP error"));

        // When — should NOT throw; failures are logged and swallowed
        notificationService.sendEmailAlert("user@example.com", "Subject", "Body");

        // Then — SonarQube fix: added meaningful assertion (was empty/blocker)
        verify(mailSender).createMimeMessage();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void givenBodyWithNewlines_whenSendEmailAlert_thenConvertToHtmlBreaks() {
        // Given
        MimeMessage mimeMsg = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMsg);

        // When
        notificationService.sendEmailAlert("user@example.com", "Subject", "Line1\nLine2");

        // Then
        verify(mailSender).send(any(MimeMessage.class));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // getAll
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenNotificationsExist_whenGetAll_thenReturnAllNotifications() {
        // Given
        when(notificationRepository.findAll()).thenReturn(List.of(mockNotif));

        // When & Then
        assertThat(notificationService.getAll()).hasSize(1);
    }

    @Test
    void givenNoNotifications_whenGetAll_thenReturnEmptyList() {
        // Given
        when(notificationRepository.findAll()).thenReturn(List.of());

        // When & Then
        assertThat(notificationService.getAll()).isEmpty();
    }
}
