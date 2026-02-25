package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.*;
import com.ecommerce.ecommerce_backend.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/cart")
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class CartController {

    private final CartService cartService;

    // 🔹 Add Item to Cart
    @PostMapping("/items")
    public ResponseEntity<String> addToCart(@RequestBody AddToCartRequest request) {

        cartService.addToCart(request);
        return ResponseEntity.ok("Product added to cart");
    }

    // 🔹 Update Quantity
    @PutMapping("/items/{productId}")
    public ResponseEntity<String> updateQuantity(@PathVariable Long productId, @RequestBody UpdateCartRequest request){

        cartService.updateQuantity(productId, request.getQuantity());
        return ResponseEntity.ok("Cart updated successfully");
    }

    // 🔹 Remove Item
    @DeleteMapping("/items/{productId}")
    public ResponseEntity<String> removeItem(@PathVariable Long productId) {

        cartService.removeItem(productId);
        return ResponseEntity.ok("Item removed from cart");
    }

    // 🔹 Apply Coupon
    @PostMapping("/coupon")
    public ResponseEntity<String> applyCoupon(@RequestBody ApplyCouponRequest request){
        cartService.applyCoupon(request.getCouponCode());
        return ResponseEntity.ok("Coupon applied successfully");
    }

    // 🔹 Remove Coupon
    @DeleteMapping("/coupon")
    public ResponseEntity<String> removeCoupon() {
        cartService.removeCoupon();
        return ResponseEntity.ok("Coupon removed");
    }

    // validate
    @PostMapping("/validate")
    public ResponseEntity<CartValidationResponse> validateCart() {
        return ResponseEntity.ok(cartService.validateCart());
    }

    // 🔹 Clear Cart
    @DeleteMapping
    public ResponseEntity<String> clearCart() {
        cartService.clearCart();
        return ResponseEntity.ok("Cart cleared");
    }

    // 🔹 View Cart Summary
    @GetMapping
    public ResponseEntity<CartResponse> viewCart() {
        return ResponseEntity.ok(cartService.viewCart());
    }

}