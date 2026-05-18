package com.booknest.notification.listener;

import com.booknest.notification.client.AuthClient;
import com.booknest.notification.config.RabbitConfig;
import com.booknest.notification.event.NotificationEvent;
import com.booknest.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes {@link NotificationEvent}s published by other BookNest services
 * (currently order-service). Persists them via the existing
 * {@link NotificationService} and dispatches emails.
 *
 * <p>If {@code email} is missing in the event, it attempts to look it up
 * from {@code auth-service} via OpenFeign.</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationListener {

    // SonarQube : constant for duplicated literal "message"
    private static final String DEFAULT_TYPE = "GENERAL";
    private static final String DEFAULT_SUBJECT_PREFIX = "BookNest – ";
    private static final String DEFAULT_SUBJECT_SUFFIX = "Update";

    private final NotificationService notificationService;
    private final AuthClient authClient;

    @RabbitListener(queues = RabbitConfig.NOTIFICATION_QUEUE,
                    containerFactory = "rabbitListenerContainerFactory")
    public void onNotificationEvent(NotificationEvent event) {
        validateEvent(event);
        log.info("Received notification event: userId={}, type={}", event.getUserId(), event.getType());

        try {
            String email = resolveEmail(event);
            String type = resolveType(event);
            String message = resolveMessage(event);

            // 1. Persist notification in DB
            notificationService.sendNotification(event.getUserId(), type, message);

            // 2. Dispatch email if we have an address
            if (email != null && !email.isBlank()) {
                String subject = resolveSubject(event);
                notificationService.sendEmailAlert(email, subject, message);
            }
        } catch (Exception ex) {
            log.error("Failed to process notification event {}: {}", event, ex.getMessage(), ex);
            throw new AmqpRejectAndDontRequeueException(
                "Processing failed; routing to DLQ", ex);
        }
    }

    private void validateEvent(NotificationEvent event) {
        if (event == null || event.getUserId() == null) {
            log.error("Discarding malformed notification event: {}", event);
            throw new AmqpRejectAndDontRequeueException("Malformed event");
        }
    }

    /**
     * Resolves the recipient email: uses the event's email if present,
     * otherwise fetches it from auth-service via OpenFeign.
     */
    private String resolveEmail(NotificationEvent event) {
        String email = event.getEmail();
        if (email != null && !email.isBlank()) {
            return email;
        }
        log.info("Email missing in event; fetching from auth-service for userId={}", event.getUserId());
        return fetchEmailFromAuthService(event.getUserId());
    }

    /**
     * Extracted to flatten the nested try-catch (SonarQube cognitive complexity fix).
     */
    private String fetchEmailFromAuthService(int userId) {
        try {
            var user = authClient.getUserById(userId);
            if (user != null) {
                return user.getEmail();
            }
        } catch (Exception e) {
            log.warn("Could not fetch user email for userId={}: {}", userId, e.getMessage());
        }
        return null;
    }

    private String resolveType(NotificationEvent event) {
        if (event.getType() == null) {
            return DEFAULT_TYPE;
        }
        return event.getType();
    }

    private String resolveMessage(NotificationEvent event) {
        if (event.getMessage() == null) {
            return "";
        }
        return event.getMessage();
    }

    /**
     * Resolves the email subject: uses the event's subject if non-blank,
     * otherwise builds one from the event type.
     * (SonarQube fix: replaced nested ternary with if-else)
     */
    private String resolveSubject(NotificationEvent event) {
        if (event.getSubject() != null && !event.getSubject().isBlank()) {
            return event.getSubject();
        }
        if (event.getType() != null) {
            return DEFAULT_SUBJECT_PREFIX + event.getType();
        }
        return DEFAULT_SUBJECT_PREFIX + DEFAULT_SUBJECT_SUFFIX;
    }
}
