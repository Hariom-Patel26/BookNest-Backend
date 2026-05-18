package com.booknest.order.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event payload published to RabbitMQ when an order-related thing happens.
 * Notification-service consumes it and persists / emails the user.
 *
 * <p>The class FQN differs from the consumer's copy on purpose — both sides
 * register the logical type-id "notificationEvent" with their Jackson mapper,
 * which lets serialization stay decoupled.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationEvent {
    /** BookNest user the notification is for. */
    private Integer userId;

    /** Maps to {@code Notification.NotificationType} (case-insensitive). */
    private String type;

    /** Body shown in the in-app notification. */
    private String message;

    /** Optional – if non-blank, an email is also dispatched. */
    private String email;

    /** Optional – email subject; falls back to a derived subject when null. */
    private String subject;

    /** Producer-side timestamp (UTC). */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}
