package com.ecommerce.ecommerce_backend.dto;

import com.ecommerce.ecommerce_backend.entity.OrderStatus;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OrderResponse {

    private Long orderId;
    private double totalAmount;
    private OrderStatus status;

}
