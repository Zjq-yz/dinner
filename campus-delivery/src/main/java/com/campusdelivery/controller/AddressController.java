package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.entity.Address;
import com.campusdelivery.service.AddressService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/address")
public class AddressController {

    private final AddressService addressService;
    private final JwtUtil jwtUtil;

    public AddressController(AddressService addressService, JwtUtil jwtUtil) {
        this.addressService = addressService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping
    public Result<List<Address>> list(HttpServletRequest request) {
        return Result.success(addressService.listByUserId(jwtUtil.getUserId(request.getHeader("Authorization"))));
    }

    @GetMapping("/{id}")
    public Result<Address> getById(@PathVariable Long id) {
        return Result.success(addressService.getById(id));
    }

    @GetMapping("/default")
    public Result<Address> getDefault(HttpServletRequest request) {
        return Result.success(addressService.getDefault(jwtUtil.getUserId(request.getHeader("Authorization"))));
    }

    @PostMapping
    public Result<Address> add(@RequestBody Address address, HttpServletRequest request) {
        address.setUserId(jwtUtil.getUserId(request.getHeader("Authorization")));
        return Result.success(addressService.add(address));
    }

    @PutMapping("/{id}")
    public Result<Address> update(@PathVariable Long id, @RequestBody Address address) {
        return Result.success(addressService.update(id, address));
    }

    @PutMapping("/{id}/default")
    public Result<?> setDefault(@PathVariable Long id, HttpServletRequest request) {
        addressService.setDefault(jwtUtil.getUserId(request.getHeader("Authorization")), id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        addressService.delete(id);
        return Result.success();
    }
}
