package com.enterprise.application.mapper;

import com.enterprise.application.dto.response.OrderResponse;
import com.enterprise.domain.entity.Order;
import com.enterprise.domain.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "status", expression = "java(order.getStatus().name())")
    OrderResponse toResponse(Order order);

    @Mapping(target = "productId", source = "item.product.id")
    @Mapping(target = "productName", source = "item.product.name")
    @Mapping(target = "subtotal", expression = "java(item.subtotal())")
    OrderResponse.OrderItemResponse toItemResponse(OrderItem item);
}
