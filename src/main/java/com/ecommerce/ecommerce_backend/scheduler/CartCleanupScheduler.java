package com.ecommerce.ecommerce_backend.scheduler;

import com.ecommerce.ecommerce_backend.entity.Cart;
import com.ecommerce.ecommerce_backend.entity.CartItem;
import com.ecommerce.ecommerce_backend.entity.Product;
import com.ecommerce.ecommerce_backend.repository.CartRepository;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CartCleanupScheduler {


    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    // 🔹 Runs every 1 hour
    @Scheduled(cron = "0 0 * * * ?")
    public void expireInactiveCarts() {

        LocalDateTime expiryTime =
                LocalDateTime.now().minusHours(24);

        List<Cart> carts = cartRepository.findAll()
                .stream()
                .filter(cart ->
                        cart.getStatus().equals("ACTIVE")
                                && cart.getLastUpdated() != null
                                && cart.getLastUpdated()
                                .isBefore(expiryTime))
                .toList();

        for (Cart cart : carts) {

            // 🔹 Release reserved stock
            for (CartItem item : cart.getItems()) {

                Product product = item.getProduct();

                product.setReservedStock(
                        product.getReservedStock()
                                - item.getQuantity()
                );

                productRepository.save(product);
            }

            // 🔹 Clear cart
            cart.getItems().clear();
            cart.setSubtotal(0);
            cart.setDiscount(0);
            cart.setTax(0);
            cart.setDeliveryCharge(0);
            cart.setTotal(0);
            cart.setAppliedCoupon(null);
            cart.setStatus("EXPIRED");

            cartRepository.save(cart);
        }

        System.out.println("Expired carts cleaned: " + carts.size());
    }


}
