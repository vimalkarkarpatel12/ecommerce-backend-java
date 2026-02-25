package com.ecommerce.ecommerce_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CartValidationResponse {

    private boolean valid;
    private String message;
    private List<String> errors;

}
