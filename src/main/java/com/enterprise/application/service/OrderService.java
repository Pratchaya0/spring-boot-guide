package com.enterprise.application.service;

import com.enterprise.application.dto.request.CreateOrderRequest;
import com.enterprise.application.dto.response.OrderResponse;
import com.enterprise.application.dto.response.PagedResponse;
import com.enterprise.application.mapper.OrderMapper;
import com.enterprise.domain.entity.Order;
import com.enterprise.domain.entity.OrderItem;
import com.enterprise.domain.entity.OrderStatus;
import com.enterprise.domain.entity.Product;
import com.enterprise.domain.event.OrderCreatedEvent;
import com.enterprise.domain.exception.BusinessException;
import com.enterprise.domain.exception.ResourceNotFoundException;
import com.enterprise.domain.repository.OrderRepository;
import com.enterprise.infrastructure.messaging.producer.OrderEventProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final OrderMapper orderMapper;
    private final OrderEventProducer orderEventProducer;

    public PagedResponse<OrderResponse> findAll(Pageable pageable) {
        Page<OrderResponse> page = orderRepository.findAll(pageable).map(orderMapper::toResponse);
        return PagedResponse.from(page);
    }

    public PagedResponse<OrderResponse> findByCustomer(UUID customerId, Pageable pageable) {
        Page<OrderResponse> page = orderRepository.findByCustomerId(customerId, pageable)
                .map(orderMapper::toResponse);
        return PagedResponse.from(page);
    }

    public OrderResponse findById(UUID id) {
        return orderMapper.toResponse(getOrderOrThrow(id));
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .totalAmount(BigDecimal.ZERO)
                .build();

        List<OrderItem> items = request.getItems().stream()
                .map(itemReq -> buildOrderItem(order, itemReq))
                .toList();

        order.getItems().addAll(items);

        BigDecimal total = items.stream()
                .map(OrderItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalAmount(total);

        Order saved = orderRepository.save(order);
        log.info("Created order id={} customerId={} total={}", saved.getId(), saved.getCustomerId(), total);

        // Publish domain event to RabbitMQ (after successful commit)
        orderEventProducer.publishOrderCreated(buildEvent(saved));

        return orderMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse updateStatus(UUID id, OrderStatus newStatus) {
        Order order = getOrderOrThrow(id);
        log.info("Order id={} status {} → {}", id, order.getStatus(), newStatus);
        order.setStatus(newStatus);
        return orderMapper.toResponse(orderRepository.save(order));
    }

    @Transactional
    public void cancelStalePendingOrders(LocalDateTime cutoff) {
        List<Order> stale = orderRepository.findStalePendingOrders(cutoff);
        stale.forEach(o -> o.setStatus(OrderStatus.CANCELLED));
        orderRepository.saveAll(stale);
        if (!stale.isEmpty()) {
            log.info("Cancelled {} stale PENDING orders older than {}", stale.size(), cutoff);
        }
    }

    private OrderItem buildOrderItem(Order order, CreateOrderRequest.OrderItemRequest req) {
        Product product = productService.getProductOrThrow(req.getProductId());
        if (product.getStock() < req.getQuantity()) {
            throw new BusinessException(
                    "Insufficient stock for product '%s'. Available: %d, Requested: %d"
                            .formatted(product.getName(), product.getStock(), req.getQuantity()));
        }
        product.decreaseStock(req.getQuantity());
        return OrderItem.builder()
                .order(order)
                .product(product)
                .quantity(req.getQuantity())
                .unitPrice(product.getPrice())
                .build();
    }

    private OrderCreatedEvent buildEvent(Order order) {
        List<OrderCreatedEvent.OrderItemEvent> itemEvents = order.getItems().stream()
                .map(i -> OrderCreatedEvent.OrderItemEvent.builder()
                        .productId(i.getProduct().getId())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .build())
                .toList();

        return OrderCreatedEvent.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .totalAmount(order.getTotalAmount())
                .items(itemEvents)
                .occurredAt(LocalDateTime.now())
                .build();
    }

    private Order getOrderOrThrow(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }
}
