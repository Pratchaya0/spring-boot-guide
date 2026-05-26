package com.enterprise.infrastructure.messaging.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.queues.order-created}")
    private String orderCreatedQueue;

    @Value("${app.rabbitmq.queues.order-created-dlq}")
    private String orderCreatedDlq;

    @Value("${app.rabbitmq.routing-keys.order-created}")
    private String orderCreatedRoutingKey;

    // ── Exchange ──────────────────────────────────────────────────────────────

    @Bean
    public TopicExchange enterpriseExchange() {
        return ExchangeBuilder.topicExchange(exchange).durable(true).build();
    }

    // ── Dead-letter queue (DLQ) — messages land here after max retries ────────

    @Bean
    public Queue orderCreatedDlq() {
        return QueueBuilder.durable(orderCreatedDlq).build();
    }

    @Bean
    public Binding orderCreatedDlqBinding() {
        return BindingBuilder.bind(orderCreatedDlq())
                .to(enterpriseExchange())
                .with(orderCreatedRoutingKey + ".dlq");
    }

    // ── Main queue — routes failed messages to DLQ ────────────────────────────

    @Bean
    public Queue orderCreatedQueue() {
        return QueueBuilder.durable(orderCreatedQueue)
                .withArgument("x-dead-letter-exchange", exchange)
                .withArgument("x-dead-letter-routing-key", orderCreatedRoutingKey + ".dlq")
                .build();
    }

    @Bean
    public Binding orderCreatedBinding() {
        return BindingBuilder.bind(orderCreatedQueue())
                .to(enterpriseExchange())
                .with(orderCreatedRoutingKey);
    }

    // ── JSON serialization for all messages ───────────────────────────────────

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf) {
        RabbitTemplate template = new RabbitTemplate(cf);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory cf) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(cf);
        factory.setMessageConverter(messageConverter());
        return factory;
    }
}
