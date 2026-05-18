package com.booknest.notification.listener;

import com.booknest.notification.client.AuthClient;
import com.booknest.notification.event.NotificationEvent;
import com.booknest.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationListenerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private NotificationListener listener;

    private NotificationEvent fullEvent;

    @BeforeEach
    void setUp() {
        fullEvent = NotificationEvent.builder()
                .userId(10)
                .type("ORDER_PLACED")
                .message("Your order was placed!")
                .email("user@example.com")
                .subject("Order Confirmation")
                .build();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // validateEvent — null/malformed events
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenNullEvent_whenOnNotificationEvent_thenRejectAndDontRequeue() {
        // When & Then
        assertThatThrownBy(() -> listener.onNotificationEvent(null))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessageContaining("Malformed event");
    }

    @Test
    void givenEventWithNullUserId_whenOnNotificationEvent_thenRejectAndDontRequeue() {
        // Given
        NotificationEvent event = NotificationEvent.builder().userId(null).build();

        // When & Then
        assertThatThrownBy(() -> listener.onNotificationEvent(event))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessageContaining("Malformed event");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Happy path — all fields present
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenCompleteEvent_whenOnNotificationEvent_thenPersistAndSendEmail() {
        // Given
        Mockito.doNothing().when(notificationService).sendEmailAlert(anyString(), anyString(), anyString());

        // When
        listener.onNotificationEvent(fullEvent);

        // Then
        verify(notificationService).sendNotification(10, "ORDER_PLACED", "Your order was placed!");
        verify(notificationService).sendEmailAlert("user@example.com", "Order Confirmation", "Your order was placed!");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // resolveEmail — email missing, fetched from auth-service
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenMissingEmail_whenOnNotificationEvent_thenFetchFromAuthService() {
        // Given — no email in event
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_PLACED").message("Order placed!")
                .email(null).subject("Subject").build();
        AuthClient.UserResponse userResponse = new AuthClient.UserResponse();
        userResponse.setEmail("fetched@example.com");
        when(authClient.getUserById(10)).thenReturn(userResponse);

        // When
        listener.onNotificationEvent(event);

        // Then — email fetched from auth-service and used for sendEmailAlert
        verify(authClient).getUserById(10);
        verify(notificationService).sendEmailAlert("fetched@example.com", "Subject", "Order placed!");
    }

    @Test
    void givenBlankEmail_whenOnNotificationEvent_thenFetchFromAuthService() {
        // Given — blank email triggers auth-service lookup
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_PLACED").message("Msg")
                .email("  ").subject("Sub").build();
        AuthClient.UserResponse userResponse = new AuthClient.UserResponse();
        userResponse.setEmail("fetched@example.com");
        when(authClient.getUserById(10)).thenReturn(userResponse);

        // When
        listener.onNotificationEvent(event);

        // Then
        verify(authClient).getUserById(10);
        verify(notificationService).sendEmailAlert(eq("fetched@example.com"), anyString(), anyString());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // fetchEmailFromAuthService — auth-service failure (catch block)
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenAuthServiceFails_whenOnNotificationEvent_thenProceedWithoutEmail() {
        // Given — auth-service throws, email stays null → no sendEmailAlert
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_PLACED").message("Msg")
                .email(null).subject("Sub").build();
        when(authClient.getUserById(10)).thenThrow(new RuntimeException("Auth down"));

        // When
        listener.onNotificationEvent(event);

        // Then — notification persisted but no email sent
        verify(notificationService).sendNotification(10, "ORDER_PLACED", "Msg");
        verify(notificationService, never()).sendEmailAlert(anyString(), anyString(), anyString());
    }

    @Test
    void givenAuthServiceReturnsNull_whenOnNotificationEvent_thenNoEmail() {
        // Given — auth returns null user
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("GENERAL").message("Hi")
                .email(null).build();
        when(authClient.getUserById(10)).thenReturn(null);

        // When
        listener.onNotificationEvent(event);

        // Then — no email sent since resolved email is null
        verify(notificationService).sendNotification(10, "GENERAL", "Hi");
        verify(notificationService, never()).sendEmailAlert(anyString(), anyString(), anyString());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // resolveType — null type defaults to "GENERAL"
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenNullType_whenOnNotificationEvent_thenDefaultToGeneral() {
        // Given
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type(null).message("Msg")
                .email("user@example.com").subject("Sub").build();

        // When
        listener.onNotificationEvent(event);

        // Then — resolveType returns "GENERAL"
        verify(notificationService).sendNotification(10, "GENERAL", "Msg");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // resolveMessage — null message defaults to ""
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenNullMessage_whenOnNotificationEvent_thenDefaultToEmptyString() {
        // Given
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("GENERAL").message(null)
                .email("user@example.com").subject("Sub").build();

        // When
        listener.onNotificationEvent(event);

        // Then — resolveMessage returns ""
        verify(notificationService).sendNotification(10, "GENERAL", "");
        verify(notificationService).sendEmailAlert("user@example.com", "Sub", "");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // resolveSubject — all three branches
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenExplicitSubject_whenOnNotificationEvent_thenUseItDirectly() {
        // Given — event has a non-blank subject
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_PLACED").message("Msg")
                .email("user@example.com").subject("My Custom Subject").build();

        // When
        listener.onNotificationEvent(event);

        // Then
        verify(notificationService).sendEmailAlert("user@example.com", "My Custom Subject", "Msg");
    }

    @Test
    void givenNullSubjectWithType_whenOnNotificationEvent_thenBuildFromType() {
        // Given — no subject but type is present
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_SHIPPED").message("Msg")
                .email("user@example.com").subject(null).build();

        // When
        listener.onNotificationEvent(event);

        // Then — subject = "BookNest – ORDER_SHIPPED"
        verify(notificationService).sendEmailAlert("user@example.com", "BookNest – ORDER_SHIPPED", "Msg");
    }

    @Test
    void givenBlankSubjectWithType_whenOnNotificationEvent_thenBuildFromType() {
        // Given — blank subject, type is present
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_PLACED").message("Msg")
                .email("user@example.com").subject("  ").build();

        // When
        listener.onNotificationEvent(event);

        // Then — subject = "BookNest – ORDER_PLACED"
        verify(notificationService).sendEmailAlert("user@example.com", "BookNest – ORDER_PLACED", "Msg");
    }

    @Test
    void givenNullSubjectAndNullType_whenOnNotificationEvent_thenUseDefaultSubject() {
        // Given — no subject AND no type
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type(null).message("Msg")
                .email("user@example.com").subject(null).build();

        // When
        listener.onNotificationEvent(event);

        // Then — subject = "BookNest – Update"
        verify(notificationService).sendEmailAlert("user@example.com", "BookNest – Update", "Msg");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Outer catch block — processing failure → DLQ
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenServiceThrows_whenOnNotificationEvent_thenRejectAndRouteToDlq() {
        // Given — sendNotification throws a transient error
        doThrow(new RuntimeException("DB Connection Lost"))
                .when(notificationService).sendNotification(anyInt(), anyString(), anyString());

        // When & Then
        assertThatThrownBy(() -> listener.onNotificationEvent(fullEvent))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessageContaining("Processing failed; routing to DLQ");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Edge case: email present but sendEmailAlert throws — still routes to DLQ
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenEmailSendFails_whenOnNotificationEvent_thenRejectAndRouteToDlq() {
        // Given — persist succeeds but email dispatch throws
        doThrow(new RuntimeException("SMTP Timeout"))
                .when(notificationService).sendEmailAlert(anyString(), anyString(), anyString());

        // When & Then
        assertThatThrownBy(() -> listener.onNotificationEvent(fullEvent))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class)
                .hasMessageContaining("Processing failed; routing to DLQ");
    }
}
