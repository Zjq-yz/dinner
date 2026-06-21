package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.service.OrderService;
import com.campusdelivery.service.StatisticsService;
import com.campusdelivery.service.MerchantService;
import com.campusdelivery.service.UserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StatisticsService statisticsService;
    private final OrderService orderService;
    private final UserService userService;
    private final MerchantService merchantService;

    public AdminController(StatisticsService statisticsService, OrderService orderService,
                           UserService userService, MerchantService merchantService) {
        this.statisticsService = statisticsService;
        this.orderService = orderService;
        this.userService = userService;
        this.merchantService = merchantService;
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.success(statisticsService.getDashboard());
    }

    @GetMapping("/orders")
    public Result<?> allOrders(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size) {
        return Result.success(orderService.listAll(PageRequest.of(page, size)));
    }

    @GetMapping("/orders/merchant/{merchantId}")
    public Result<?> merchantOrders(@PathVariable Long merchantId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        return Result.success(orderService.listByMerchant(merchantId, PageRequest.of(page, size)));
    }

    @GetMapping("/users")
    public Result<?> allUsers(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.listUsers(PageRequest.of(page, size)));
    }

    @PutMapping("/users/{id}/role")
    public Result<?> updateUserRole(@PathVariable Long id, @RequestParam String role) {
        userService.updateRole(id, role);
        return Result.success();
    }
}
