package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.entity.CartItem;
import com.campusdelivery.service.CartService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;
    private final JwtUtil jwtUtil;

    public CartController(CartService cartService, JwtUtil jwtUtil) {
        this.cartService = cartService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping
    public Result<Map<String, Object>> getCart(HttpServletRequest request) {
        return Result.success(cartService.getCart(jwtUtil.getUserId(request.getHeader("Authorization"))));
    }

    @PostMapping("/add")
    public Result<CartItem> add(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long dishId = Long.valueOf(body.get("dishId").toString());
        Integer quantity = body.get("quantity") != null ? Integer.valueOf(body.get("quantity").toString()) : 1;
        return Result.success(cartService.addItem(jwtUtil.getUserId(request.getHeader("Authorization")), dishId, quantity));
    }

    @PutMapping("/{cartItemId}")
    public Result<CartItem> updateQuantity(@PathVariable Long cartItemId,
                                           @RequestBody Map<String, Object> body) {
        Integer quantity = Integer.valueOf(body.get("quantity").toString());
        return Result.success(cartService.updateQuantity(cartItemId, quantity));
    }

    @DeleteMapping("/{cartItemId}")
    public Result<?> remove(@PathVariable Long cartItemId) {
        cartService.removeItem(cartItemId);
        return Result.success();
    }

    @DeleteMapping("/clear")
    public Result<?> clear(HttpServletRequest request) {
        cartService.clear(jwtUtil.getUserId(request.getHeader("Authorization")));
        return Result.success();
    }
}
