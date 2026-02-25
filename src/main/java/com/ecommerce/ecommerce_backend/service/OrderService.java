package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.OrderResponse;
import com.ecommerce.ecommerce_backend.entity.*;
import com.ecommerce.ecommerce_backend.repository.CartRepository;
import com.ecommerce.ecommerce_backend.repository.OrderRepository;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import com.ecommerce.ecommerce_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    private User getLoggedInUser() {
        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow();
    }


    public OrderResponse checkout() {

        User user = getLoggedInUser();

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        // 🔹 Create Order
        Order order = Order.builder()
                .user(user)
                .subtotal(cart.getSubtotal())
                .discount(cart.getDiscount())
                .tax(cart.getTax())
                .deliveryCharge(cart.getDeliveryCharge())
                .totalAmount(cart.getTotal())
                .status(OrderStatus.CREATED)
                .createdAt(LocalDateTime.now())
                .build();

        List<OrderItem> orderItems = cart.getItems()
                .stream()
                .map(cartItem -> {

                    Product product = cartItem.getProduct();

                    // 🔹 Convert reserved → sold
                    product.setReservedStock(
                            product.getReservedStock()
                                    - cartItem.getQuantity()
                    );

                    product.setStock(
                            product.getStock()
                                    - cartItem.getQuantity()
                    );

                    productRepository.save(product);

                    return OrderItem.builder()
                            .product(product)
                            .quantity(cartItem.getQuantity())
                            .priceAtPurchase(cartItem.getPrice())
                            .totalPrice(cartItem.getPrice()
                                    * cartItem.getQuantity())
                            .order(order)
                            .build();

                }).toList();

        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        // 🔹 Clear Cart Safely
        cart.getItems().clear();
        cart.setSubtotal(0);
        cart.setDiscount(0);
        cart.setTax(0);
        cart.setDeliveryCharge(0);
        cart.setTotal(0);
        cart.setAppliedCoupon(null);
        cart.setStatus("CHECKED_OUT");
        cart.setLastUpdated(LocalDateTime.now());

        cartRepository.save(cart);

        return OrderResponse.builder()
                .orderId(savedOrder.getId())
                .totalAmount(savedOrder.getTotalAmount())
                .status(savedOrder.getStatus())
                .build();
    }

    public List<Order> getMyOrders() {
        User user = getLoggedInUser();
        return orderRepository.findByUserId(user.getId());
    }

    // 🔹 Get All Orders (Admin)
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }

    // 🔹 Get Order By ID
    public Order getOrderById(Long orderId){
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order Not Found"));

    }

    // 🔹 Update Order Status
    public Order updateOrderStatus(Long orderId, OrderStatus newStaus){
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order Not Found"));

        OrderStatus currentStatus = order.getStatus();

        // Prevent invalid transitions
        if (currentStatus == OrderStatus.DELIVERED || currentStatus == OrderStatus.CANCELLED) {
            throw new RuntimeException("Order cannot be modified");
        }

        if (currentStatus == OrderStatus.SHIPPED && newStaus == OrderStatus.CANCELLED){
            throw new RuntimeException("Order cannot be modified");
        }

        if (newStaus == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                Product product = item.getProduct();

                product.setStock(
                        product.getStock() + item.getQuantity()
                );

                productRepository.save(product);
            }
        }

        order.setStatus(newStaus);

        return orderRepository.save(order);
    }
}