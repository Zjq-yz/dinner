package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.entity.Cart;
import com.campusdelivery.entity.CartItem;
import com.campusdelivery.entity.Dish;
import com.campusdelivery.repository.CartItemRepository;
import com.campusdelivery.repository.CartRepository;
import com.campusdelivery.repository.DishRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final DishRepository dishRepository;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository, DishRepository dishRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.dishRepository = dishRepository;
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setUserId(userId);
            return cartRepository.save(cart);
        });
    }

    @Transactional
    public CartItem addItem(Long userId, Long dishId, Integer quantity) {
        Dish dish = dishRepository.findById(dishId)
                .orElseThrow(() -> new BusinessException("菜品不存在"));
        if (dish.getStock() < quantity) {
            throw new BusinessException("库存不足");
        }
        Cart cart = getOrCreateCart(userId);
        Optional<CartItem> exist = cartItemRepository.findByCartIdAndDishId(cart.getId(), dishId);
        if (exist.isPresent()) {
            CartItem item = exist.get();
            item.setQuantity(item.getQuantity() + quantity);
            return cartItemRepository.save(item);
        }
        CartItem item = new CartItem();
        item.setCartId(cart.getId());
        item.setDishId(dishId);
        item.setQuantity(quantity);
        return cartItemRepository.save(item);
    }

    @Transactional
    public CartItem updateQuantity(Long cartItemId, Integer quantity) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new BusinessException("购物车项不存在"));
        item.setQuantity(quantity);
        return cartItemRepository.save(item);
    }

    public void removeItem(Long cartItemId) {
        cartItemRepository.deleteById(cartItemId);
    }

    @Transactional
    public void clear(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cartItemRepository.deleteByCartId(cart.getId());
    }

    public Map<String, Object> getCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        List<CartItem> items = cartItemRepository.findByCartId(cart.getId());
        List<Map<String, Object>> result = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int totalCount = 0;

        for (CartItem item : items) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", item.getId());
            map.put("quantity", item.getQuantity());
            totalCount += item.getQuantity();
            Dish dish = dishRepository.findById(item.getDishId()).orElse(null);
            if (dish != null) {
                map.put("dishId", dish.getId());
                map.put("dishName", dish.getName());
                map.put("image", dish.getImage());
                map.put("price", dish.getPrice());
                map.put("stock", dish.getStock());
                total = total.add(dish.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
            result.add(map);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("items", result);
        data.put("total", total);
        data.put("count", totalCount);
        return data;
    }

    public List<CartItem> getCartItems(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return cartItemRepository.findByCartId(cart.getId());
    }
}
