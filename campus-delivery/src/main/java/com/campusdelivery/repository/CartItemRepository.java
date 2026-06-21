package com.campusdelivery.repository;

import com.campusdelivery.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByCartId(Long cartId);
    Optional<CartItem> findByCartIdAndDishId(Long cartId, Long dishId);
    void deleteByCartId(Long cartId);
}
