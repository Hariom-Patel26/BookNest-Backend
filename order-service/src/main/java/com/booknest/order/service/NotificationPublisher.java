package com.booknest.order.service;

import com.booknest.order.config.RabbitConfig;
import com.booknest.order.event.NotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Publishes {@link NotificationEvent}s to RabbitMQ for asynchronous dispatch
 * by notification-service.
 *
 * <p><b>Resilience:</b> {@link #publishSafe} catches any AMQP failure and
 * logs it. The caller's transactional flow (placing an order, etc.) is
 * never interrupted by a broker outage. If RabbitMQ comes back later, the
 * notification simply wasn't sent — but the order is still saved.</p>
 *
 * <p><b>Optional bean:</b> the {@link RabbitTemplate} is autowired with
 * {@code required=false} so the surrounding service still starts (and tests
 * still run) even when AMQP starter is excluded or broker unreachable.</p>
 */
@Service
@Slf4j
public class NotificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.notifications.exchange:" + RabbitConfig.NOTIFICATION_EXCHANGE + "}")
    private String exchange;

    @Value("${app.notifications.routing-key:" + RabbitConfig.NOTIFICATION_ROUTING_KEY + "}")
    private String routingKey;

    public NotificationPublisher(@Autowired(required = false) RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Best-effort publish; swallows errors. Use this from transactional code paths. */
    public void publishSafe(Integer userId, String type, String message) {
        publishSafe(NotificationEvent.builder()
            .userId(userId)
            .type(type)
            .message(message)
            .build());
    }

    public void publishSafe(NotificationEvent event) {
        if (rabbitTemplate == null) {
            log.debug("RabbitTemplate not available; skipping notification publish: {}", event);
            return;
        }
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Published notification event: userId={}, type={}", event.getUserId(), event.getType());
        } catch (AmqpException ex) {
            log.warn("Failed to publish notification event (broker down?): userId={}, type={}, error={}",
                event.getUserId(), event.getType(), ex.getMessage());
        } catch (Exception ex) {
            log.warn("Unexpected error publishing notification: {}", ex.getMessage());
        }
    }
}
