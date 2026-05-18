package com.booknest.order.config;

import com.booknest.order.event.NotificationEvent;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * RabbitMQ producer configuration for order-service.
 *
 * <p>Sends {@link NotificationEvent} messages to a topic exchange. The
 * notification-service binds its queue to the same exchange and routing key.</p>
 *
 * <p>Decoupling: both sides register the logical type-id <code>"notificationEvent"</code>
 * in their Jackson type mapper. The producer puts that string in the
 * <code>__TypeId__</code> header instead of the FQN, so the consumer (whose
 * NotificationEvent lives in a different package) deserialises cleanly.</p>
 */
@Configuration
public class RabbitConfig {

    public static final String NOTIFICATION_EXCHANGE = "booknest.notifications.exchange";
    public static final String NOTIFICATION_QUEUE    = "booknest.notifications.queue";
    public static final String NOTIFICATION_ROUTING_KEY = "notification.dispatch";
    public static final String NOTIFICATION_DLQ      = "booknest.notifications.dlq";
    public static final String NOTIFICATION_DLX      = "booknest.notifications.dlx";

    @Value("${app.notifications.exchange:" + NOTIFICATION_EXCHANGE + "}")
    private String exchangeName;

    @Value("${app.notifications.queue:" + NOTIFICATION_QUEUE + "}")
    private String queueName;

    @Value("${app.notifications.routing-key:" + NOTIFICATION_ROUTING_KEY + "}")
    private String routingKey;

    // ─── Topology (idempotent: declared on every startup, no-op if exists) ──

    @Bean
    TopicExchange notificationExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    TopicExchange notificationDlx() {
        return new TopicExchange(NOTIFICATION_DLX, true, false);
    }

    @Bean
    Queue notificationQueue() {
        return QueueBuilder.durable(queueName)
            .withArgument("x-dead-letter-exchange", NOTIFICATION_DLX)
            .withArgument("x-dead-letter-routing-key", "notification.dead")
            .build();
    }

    @Bean
    Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(NOTIFICATION_DLQ).build();
    }

    @Bean
    Binding notificationBinding(Queue notificationQueue, TopicExchange notificationExchange) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(routingKey);
    }

    @Bean
    Binding notificationDlqBinding(Queue notificationDeadLetterQueue, TopicExchange notificationDlx) {
        return BindingBuilder.bind(notificationDeadLetterQueue).to(notificationDlx).with("notification.dead");
    }

    // ─── Message converter with logical type-id mapping ─────────────────────

    @Bean
    Jackson2JsonMessageConverter jsonMessageConverter(com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("com.booknest.*", "java.util", "java.lang");
        // Maps the local class to the logical id "notificationEvent"
        typeMapper.setIdClassMapping(Map.of("notificationEvent", NotificationEvent.class));
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         Jackson2JsonMessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        template.setExchange(exchangeName);
        template.setRoutingKey(routingKey);
        return template;
    }

    public String getExchangeName() { return exchangeName; }
    public String getRoutingKey()  { return routingKey; }
}
