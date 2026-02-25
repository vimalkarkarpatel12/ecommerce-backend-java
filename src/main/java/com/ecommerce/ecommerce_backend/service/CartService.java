package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.*;
import com.ecommerce.ecommerce_backend.entity.*;
import com.ecommerce.ecommerce_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;

    private User getLoggedInUser() {
        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow();
    }

    private Cart getOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart cart = Cart.builder()
                            .user(user)
                            .subtotal(0)
                            .discount(0)
                            .total(0)
                            .status("ACTIVE")
                            .lastUpdated(LocalDateTime.now())
                            .build();
                    return cartRepository.save(cart);
                });
    }

    // =============================
    // 🔹 ADD TO CART (RESERVE STOCK)
    // =============================
    public void addToCart(AddToCartRequest request) {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        Product product = productRepository
                .findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (request.getQuantity() <= 0) {
            throw new RuntimeException("Quantity must be greater than 0");
        }

        Optional<CartItem> existingItem = cart.getItems()
                .stream()
                .filter(item ->
                        item.getProduct().getId().equals(product.getId()))
                .findFirst();

        int quantityToReserve = request.getQuantity();

        if (quantityToReserve > product.getAvailableStock()) {
            throw new RuntimeException("Insufficient available stock");
        }

        if (existingItem.isPresent()) {

            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + quantityToReserve);

        } else {

            CartItem item = CartItem.builder()
                    .product(product)
                    .quantity(quantityToReserve)
                    .price(product.getPrice())
                    .cart(cart)
                    .build();

            cart.getItems().add(item);
        }

        // 🔹 Reserve Stock
        product.setReservedStock(
                product.getReservedStock() + quantityToReserve
        );

        productRepository.save(product);

        cart.setLastUpdated(LocalDateTime.now());
        cart.setStatus("ACTIVE");

        recalculateCart(cart);
    }

    // =============================
    // 🔹 UPDATE QUANTITY
    // =============================
    public void updateQuantity(Long productId, int newQuantity) {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        CartItem item = cart.getItems()
                .stream()
                .filter(ci -> ci.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException("Item not found in cart"));

        Product product = item.getProduct();
        int oldQuantity = item.getQuantity();

        if (newQuantity <= 0) {
            removeItem(productId);
            return;
        }

        int difference = newQuantity - oldQuantity;

        if (difference > 0) {
            if (difference > product.getAvailableStock()) {
                throw new RuntimeException("Not enough stock available");
            }
            product.setReservedStock(
                    product.getReservedStock() + difference);
        } else {
            product.setReservedStock(
                    product.getReservedStock() + difference); // release
        }

        item.setQuantity(newQuantity);
        productRepository.save(product);

        cart.setLastUpdated(LocalDateTime.now());
        recalculateCart(cart);
    }

    // =============================
    // 🔹 REMOVE ITEM (RELEASE STOCK)
    // =============================
    public void removeItem(Long productId) {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        CartItem item = cart.getItems()
                .stream()
                .filter(ci -> ci.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException("Item not found in cart"));

        Product product = item.getProduct();

        // 🔹 Release Reserved Stock
        product.setReservedStock(
                product.getReservedStock() - item.getQuantity()
        );

        productRepository.save(product);

        cart.getItems().remove(item);

        cart.setLastUpdated(LocalDateTime.now());
        recalculateCart(cart);
    }

    // =============================
    // 🔹 CLEAR CART (RELEASE ALL)
    // =============================
    public void clearCart() {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        for (CartItem item : cart.getItems()) {

            Product product = item.getProduct();

            product.setReservedStock(
                    product.getReservedStock() - item.getQuantity()
            );

            productRepository.save(product);
        }

        cart.getItems().clear();
        cart.setAppliedCoupon(null);
        cart.setLastUpdated(LocalDateTime.now());

        recalculateCart(cart);
    }

    // =============================
    // 🔹 APPLY COUPON
    // =============================
    public void applyCoupon(String code) {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        Coupon coupon = couponRepository
                .findByCode(code)
                .orElseThrow(() ->
                        new RuntimeException("Invalid coupon"));

        if (!coupon.isActive()) {
            throw new RuntimeException("Coupon not active");
        }

        if (coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Coupon expired");
        }

        if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new RuntimeException("Coupon usage limit exceeded");
        }

        cart.setAppliedCoupon(coupon);
        cart.setLastUpdated(LocalDateTime.now());

        recalculateCart(cart);
    }

    // =============================
    // 🔹 VIEW CART
    // =============================
    public CartResponse viewCart() {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        List<CartItemResponse> itemResponses = cart.getItems()
                .stream()
                .map(item ->
                        CartItemResponse.builder()
                                .productId(item.getProduct().getId())
                                .productName(item.getProduct().getName())
                                .imageUrl(item.getProduct().getImageUrl())
                                .price(item.getPrice())
                                .quantity(item.getQuantity())
                                .totalPrice(item.getPrice() * item.getQuantity())
                                .availableStock(item.getProduct().getAvailableStock())
                                .build())
                .toList();

        int totalItems = cart.getItems()
                .stream()
                .mapToInt(CartItem::getQuantity)
                .sum();

        return CartResponse.builder()
                .items(itemResponses)
                .subtotal(cart.getSubtotal())
                .discount(cart.getDiscount())
                .tax(cart.getTax())
                .deliveryCharge(cart.getDeliveryCharge())
                .total(cart.getTotal())
                .totalItems(totalItems)
                .cartStatus(cart.getStatus())
                .build();
    }

    // =============================
    // 🔹 REMOVE COUPON
    // =============================
        public void removeCoupon() {

            User user = getLoggedInUser();
            Cart cart = getOrCreateCart(user);

            if (cart.getAppliedCoupon() == null) {
                throw new RuntimeException("No coupon applied to cart");
            }

            cart.setAppliedCoupon(null);

            cart.setLastUpdated(LocalDateTime.now());

            recalculateCart(cart);
        }


    // =============================
    // 🔹 Validate Cart
    // =============================
    public CartValidationResponse validateCart() {

        User user = getLoggedInUser();
        Cart cart = getOrCreateCart(user);

        List<String> errors = new ArrayList<>();

        if (cart.getStatus().equals("EXPIRED")) {
            errors.add("Cart has expired");
        }

        if (cart.getItems().isEmpty()) {
            errors.add("Cart is empty");
        }

        // 🔹 Validate Each Item
        for (CartItem item : cart.getItems()) {

            Product product = item.getProduct();

            // Stock validation
            if (item.getQuantity() > product.getAvailableStock()) {
                errors.add("Insufficient stock for product: "
                        + product.getName());
            }

            // Price validation
            if (item.getPrice() != product.getPrice()) {
                errors.add("Price changed for product: "
                        + product.getName());
            }
        }

        // 🔹 Validate Coupon
        if (cart.getAppliedCoupon() != null) {

            Coupon coupon = cart.getAppliedCoupon();

            if (!coupon.isActive()) {
                errors.add("Coupon is not active");
            }

            if (coupon.getExpiryDate().isBefore(LocalDateTime.now())) {
                errors.add("Coupon expired");
            }

            if (coupon.getUsedCount() >= coupon.getUsageLimit()) {
                errors.add("Coupon usage limit exceeded");
            }

            if (cart.getSubtotal() < coupon.getMinimumOrderAmount()) {
                errors.add("Minimum order amount not met for coupon");
            }
        }

        if (errors.isEmpty()) {
            return CartValidationResponse.builder()
                    .valid(true)
                    .message("Cart is valid for checkout")
                    .errors(null)
                    .build();
        }

        return CartValidationResponse.builder()
                .valid(false)
                .message("Cart validation failed")
                .errors(errors)
                .build();

    }




    // =============================
    // 🔹 RE-CALCULATE CART
    // =============================
    private void recalculateCart(Cart cart) {

        double subtotal = cart.getItems()
                .stream()
                .mapToDouble(item ->
                        item.getPrice() * item.getQuantity())
                .sum();

        double discount = 0;

        if (cart.getAppliedCoupon() != null) {

            Coupon coupon = cart.getAppliedCoupon();

            discount = subtotal *
                    (coupon.getDiscountPercentage() / 100);

            if (discount > coupon.getMaxDiscountAmount()) {
                discount = coupon.getMaxDiscountAmount();
            }
        }

        double taxableAmount = subtotal - discount;
        double tax = taxableAmount * 0.18;
        double deliveryCharge = subtotal >= 1000 ? 0 : 50;
        double total = taxableAmount + tax + deliveryCharge;

        cart.setSubtotal(subtotal);
        cart.setDiscount(discount);
        cart.setTax(tax);
        cart.setDeliveryCharge(deliveryCharge);
        cart.setTotal(total);

        cartRepository.save(cart);
    }
}