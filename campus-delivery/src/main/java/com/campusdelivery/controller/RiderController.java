package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.entity.*;
import com.campusdelivery.service.RiderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/rider")
public class RiderController {

    private final RiderService riderService;
    private final JwtUtil jwtUtil;

    public RiderController(RiderService riderService, JwtUtil jwtUtil) {
        this.riderService = riderService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public Result<Rider> register(@RequestBody Map<String, String> body, HttpServletRequest request) {
        return Result.success(riderService.registerRider(jwtUtil.getUserId(request.getHeader("Authorization")), body.get("realName"), body.get("phone")));
    }

    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size) {
        return Result.success(riderService.list(PageRequest.of(page, size)));
    }

    @GetMapping("/info")
    public Result<Rider> info(HttpServletRequest request) {
        return Result.success(riderService.getByUserId(jwtUtil.getUserId(request.getHeader("Authorization"))));
    }

    @PutMapping("/status")
    public Result<?> updateStatus(@RequestBody Map<String, String> body, HttpServletRequest request) {
        riderService.updateStatus(jwtUtil.getUserId(request.getHeader("Authorization")), body.get("status"));
        return Result.success();
    }

    @GetMapping("/orders")
    public Result<?> myOrders(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              HttpServletRequest request) {
        Rider rider = riderService.getByUserId(jwtUtil.getUserId(request.getHeader("Authorization")));
        return Result.success(riderService.getMyOrders(rider.getId(), PageRequest.of(page, size)));
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(HttpServletRequest request) {
        Rider rider = riderService.getByUserId(jwtUtil.getUserId(request.getHeader("Authorization")));
        return Result.success(riderService.getRiderStats(rider.getId()));
    }
}
