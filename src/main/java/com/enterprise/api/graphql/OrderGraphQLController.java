package com.enterprise.api.graphql;

import com.enterprise.application.dto.request.CreateOrderRequest;
import com.enterprise.application.dto.response.OrderResponse;
import com.enterprise.application.dto.response.PagedResponse;
import com.enterprise.application.service.OrderService;
import com.enterprise.domain.entity.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class OrderGraphQLController {

    private final OrderService orderService;

    @QueryMapping
    public PagedResponse<OrderResponse> orders(@Argument int page, @Argument int size) {
        return orderService.findAll(PageRequest.of(page, size));
    }

    @QueryMapping
    public OrderResponse order(@Argument String id) {
        return orderService.findById(UUID.fromString(id));
    }

    @QueryMapping
    public PagedResponse<OrderResponse> ordersByCustomer(
            @Argument String customerId, @Argument int page, @Argument int size) {
        return orderService.findByCustomer(UUID.fromString(customerId), PageRequest.of(page, size));
    }

    @MutationMapping
    public OrderResponse createOrder(@Argument Map<String, Object> input) {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setCustomerId(UUID.fromString((String) input.get("customerId")));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rawItems = (List<Map<String, Object>>) input.get("items");
        List<CreateOrderRequest.OrderItemRequest> items = rawItems.stream()
                .map(i -> {
                    CreateOrderRequest.OrderItemRequest item = new CreateOrderRequest.OrderItemRequest();
                    item.setProductId(UUID.fromString((String) i.get("productId")));
                    item.setQuantity((Integer) i.get("quantity"));
                    return item;
                }).toList();
        req.setItems(items);

        return orderService.create(req);
    }

    @MutationMapping
    public OrderResponse updateOrderStatus(@Argument String id, @Argument String status) {
        return orderService.updateStatus(UUID.fromString(id), OrderStatus.valueOf(status));
    }
}
