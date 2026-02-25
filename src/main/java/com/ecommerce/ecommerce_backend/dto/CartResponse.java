package com.ecommerce.ecommerce_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CartResponse {

    private List<CartItemResponse> items;


    // Pricing Breakdown
    private double subtotal;
    private double discount;
    private double tax;
    private double deliveryCharge;
    private double total;

    // Metadata
    private int totalItems;
    private String cartStatus; // ACTIVE, EXPIRED, CHECKED_OUT

}
