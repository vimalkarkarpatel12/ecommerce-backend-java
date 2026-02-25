package com.ecommerce.ecommerce_backend.dto;

import lombok.Data;
import org.springframework.stereotype.Component;

@Data
public class AddToCartRequest {

    private Long productId;
    private int quantity;

}