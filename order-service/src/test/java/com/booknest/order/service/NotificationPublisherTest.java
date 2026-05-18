package com.booknest.order.service;

import com.booknest.order.event.NotificationEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private NotificationPublisher notificationPublisher;

    // ═══════════════════════════════════════════════════════════════════════════
    // publishSafe(Integer, String, String) — convenience overload
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenValidParams_whenPublishSafe_thenDelegateToRabbitTemplate() {
        // Given
        ReflectionTestUtils.setField(notificationPublisher, "exchange", "test.exchange");
        ReflectionTestUtils.setField(notificationPublisher, "routingKey", "test.key");

        // When
        notificationPublisher.publishSafe(10, "ORDER_PLACED", "Order placed!");

        // Then
        verify(rabbitTemplate).convertAndSend(eq("test.exchange"), eq("test.key"), any(NotificationEvent.class));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // publishSafe(NotificationEvent) — all branches
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    void givenNullRabbitTemplate_whenPublishSafe_thenSkipGracefully() {
        // Given — construct publisher with null template
        NotificationPublisher publisher = new NotificationPublisher(null);
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("TEST").message("msg").build();

        // When & Then — should NOT throw
        assertThatCode(() -> publisher.publishSafe(event)).doesNotThrowAnyException();
    }

    @Test
    void givenAmqpException_whenPublishSafe_thenSwallowAndLog() {
        // Given
        ReflectionTestUtils.setField(notificationPublisher, "exchange", "test.exchange");
        ReflectionTestUtils.setField(notificationPublisher, "routingKey", "test.key");
        doThrow(new AmqpException("Broker down"))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(NotificationEvent.class));

        // When & Then — should NOT throw
        assertThatCode(() -> notificationPublisher.publishSafe(10, "TYPE", "msg"))
                .doesNotThrowAnyException();
    }

    @Test
    void givenUnexpectedException_whenPublishSafe_thenSwallowAndLog() {
        // Given — generic exception (not AmqpException)
        ReflectionTestUtils.setField(notificationPublisher, "exchange", "test.exchange");
        ReflectionTestUtils.setField(notificationPublisher, "routingKey", "test.key");
        doThrow(new RuntimeException("Unexpected"))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(NotificationEvent.class));

        // When & Then — should NOT throw
        assertThatCode(() -> notificationPublisher.publishSafe(10, "TYPE", "msg"))
                .doesNotThrowAnyException();
    }

    @Test
    void givenValidEvent_whenPublishSafe_thenSuccess() {
        // Given
        ReflectionTestUtils.setField(notificationPublisher, "exchange", "test.exchange");
        ReflectionTestUtils.setField(notificationPublisher, "routingKey", "test.key");
        NotificationEvent event = NotificationEvent.builder()
                .userId(10).type("ORDER_PLACED").message("Done").build();

        // When
        notificationPublisher.publishSafe(event);

        // Then
        verify(rabbitTemplate).convertAndSend("test.exchange", "test.key", event);
    }
}
