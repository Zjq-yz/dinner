package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.dto.OrderCreateDTO;
import com.campusdelivery.entity.OrderInfo;
import com.campusdelivery.entity.OrderItem;
import com.campusdelivery.service.OrderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;
    private final JwtUtil jwtUtil;

    public OrderController(OrderService orderService, JwtUtil jwtUtil) {
        this.orderService = orderService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping
    public Result<OrderInfo> create(@RequestBody OrderCreateDTO dto, HttpServletRequest request) {
        return Result.success(orderService.createOrder(jwtUtil.getUserId(request.getHeader("Authorization")), dto.getMerchantId(), dto.getAddressId(), dto.getDeliveryFee(), dto.getRemark()));
    }

    @PutMapping("/{id}/pay")
    public Result<OrderInfo> pay(@PathVariable Long id) {
        return Result.success(orderService.payOrder(id));
    }

    @PutMapping("/{id}/status")
    public Result<OrderInfo> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return Result.success(orderService.updateStatus(id, status));
    }

    @PutMapping("/{id}/assign")
    public Result<OrderInfo> assignRider(@PathVariable Long id, @RequestParam Long riderId) {
        return Result.success(orderService.assignRider(id, riderId));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(orderService.getOrderDetail(id));
    }

    @GetMapping("/no/{orderNo}")
    public Result<OrderInfo> byNo(@PathVariable String orderNo) {
        return Result.success(orderService.getByOrderNo(orderNo));
    }

    @GetMapping("/my")
    public Result<?> myOrders(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              HttpServletRequest request) {
        return Result.success(orderService.listByUser(jwtUtil.getUserId(request.getHeader("Authorization")), PageRequest.of(page, size)));
    }

    @GetMapping("/items/{orderId}")
    public Result<List<OrderItem>> items(@PathVariable Long orderId) {
        return Result.success(orderService.getOrderItems(orderId));
    }

    @GetMapping("/all")
    public Result<?> all(@RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "10") int size) {
        return Result.success(orderService.listAll(PageRequest.of(page, size)));
    }
}
