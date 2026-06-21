package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.dto.LoginDTO;
import com.campusdelivery.dto.SmsLoginDTO;
import com.campusdelivery.entity.User;
import com.campusdelivery.service.UserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody LoginDTO dto) {
        String token = userService.login(dto.getCode());
        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        return Result.success(data);
    }

    @GetMapping("/sms/send")
    public Result<?> sendSms(@RequestParam String phone) {
        userService.sendSmsCode(phone);
        return Result.success("验证码已发送");
    }

    @PostMapping("/sms/login")
    public Result<Map<String, String>> smsLogin(@RequestBody SmsLoginDTO dto) {
        String token = userService.smsLogin(dto.getPhone(), dto.getCode());
        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        return Result.success(data);
    }

    @GetMapping("/info")
    public Result<User> info(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        return Result.success(userService.getCurrentUser(token));
    }

    @PutMapping
    public Result<User> update(@RequestBody User updateData, HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        return Result.success(userService.updateUser(jwtUtil.getUserId(token), updateData));
    }

    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.listUsers(PageRequest.of(page, size)));
    }

    @PutMapping("/{id}/role")
    public Result<?> updateRole(@PathVariable Long id, @RequestParam String role) {
        userService.updateRole(id, role);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<?> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return Result.success();
    }
}
