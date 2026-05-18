package com.booknest.notification.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Consumer-side mirror of the producer event. Identical field names so Jackson
 * deserialises cleanly. The mapping producer-class → this class is wired up in
 * {@link com.booknest.notification.config.RabbitConfig}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationEvent {
    private Integer userId;
    private String type;
    private String message;
    private String email;
    private String subject;
    private LocalDateTime timestamp;
}
