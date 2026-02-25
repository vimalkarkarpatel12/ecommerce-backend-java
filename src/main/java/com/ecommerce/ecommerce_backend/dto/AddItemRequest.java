package com.ecommerce.ecommerce_backend.dto;

import lombok.Data;

@Data
public class AddItemRequest {
    private Long productId;
    private int quantity;
}
