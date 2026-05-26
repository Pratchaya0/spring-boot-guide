package com.enterprise.infrastructure.messaging.consumer;

import com.enterprise.domain.event.OrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderEventConsumer {

    /**
     * Processes OrderCreatedEvent from RabbitMQ.
     *
     * In a real system this would trigger: invoice generation, notification
     * service, warehouse pick-ticket creation, analytics event, etc.
     * Messages that throw an exception are retried per the listener retry
     * policy defined in application.yml, then routed to the DLQ.
     */
    @RabbitListener(queues = "${app.rabbitmq.queues.order-created}")
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Received OrderCreatedEvent: orderId={} customerId={} total={}",
                event.getOrderId(), event.getCustomerId(), event.getTotalAmount());

        // Simulate downstream processing
        processOrderCreated(event);
    }

    @RabbitListener(queues = "${app.rabbitmq.queues.order-created-dlq}")
    public void handleOrderCreatedDlq(OrderCreatedEvent event) {
        // DLQ handler — alert, store to dead-letter DB table, notify on-call, etc.
        log.error("OrderCreatedEvent landed in DLQ after retries: orderId={}", event.getOrderId());
    }

    private void processOrderCreated(OrderCreatedEvent event) {
        log.info("Processing {} item(s) for orderId={}", event.getItems().size(), event.getOrderId());
        // e.g. call notification service, update analytics, etc.
    }
}
