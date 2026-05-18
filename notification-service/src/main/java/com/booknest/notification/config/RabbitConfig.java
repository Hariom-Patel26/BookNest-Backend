package com.booknest.notification.config;

import com.booknest.notification.event.NotificationEvent;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * Consumer-side RabbitMQ configuration.
 *
 * <p>Declares the exact same exchange / queue / routing-key as the producer
 * (order-service) so we share topology. Topology declarations are idempotent —
 * whichever service starts first creates them.</p>
 *
 * <p>The Jackson type mapper maps the logical type-id <code>"notificationEvent"</code>
 * (set by the producer) to <em>this</em> service's NotificationEvent class,
 * even though their fully-qualified names differ.</p>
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

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public TopicExchange notificationDlx() {
        return new TopicExchange(NOTIFICATION_DLX, true, false);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(queueName)
            .withArgument("x-dead-letter-exchange", NOTIFICATION_DLX)
            .withArgument("x-dead-letter-routing-key", "notification.dead")
            .build();
    }

    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(NOTIFICATION_DLQ).build();
    }

    @Bean
    public Binding notificationBinding(Queue notificationQueue, TopicExchange notificationExchange) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(routingKey);
    }

    @Bean
    public Binding notificationDlqBinding(Queue notificationDeadLetterQueue, TopicExchange notificationDlx) {
        return BindingBuilder.bind(notificationDeadLetterQueue).to(notificationDlx).with("notification.dead");
    }

    // ─── Decoupled JSON converter ───────────────────────────────────────────
    // Producer's NotificationEvent has a different FQN. We map the logical
    // type-id "notificationEvent" -> this side's class so deserialisation works.
    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter(com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("com.booknest.*", "java.util", "java.lang");
        typeMapper.setIdClassMapping(Map.of("notificationEvent", NotificationEvent.class));
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter jsonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        factory.setDefaultRequeueRejected(false); // bad messages -> DLQ, not infinite loop
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(5);
        return factory;
    }
}
