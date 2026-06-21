package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.entity.DeliveryArea;
import com.campusdelivery.service.DeliveryAreaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/delivery-area")
public class DeliveryAreaController {

    private final DeliveryAreaService deliveryAreaService;

    public DeliveryAreaController(DeliveryAreaService deliveryAreaService) {
        this.deliveryAreaService = deliveryAreaService;
    }

    @GetMapping("/merchant/{merchantId}")
    public Result<List<DeliveryArea>> list(@PathVariable Long merchantId) {
        return Result.success(deliveryAreaService.listByMerchant(merchantId));
    }

    @PostMapping
    public Result<DeliveryArea> add(@RequestBody DeliveryArea area) {
        return Result.success(deliveryAreaService.add(area));
    }

    @PutMapping("/{id}")
    public Result<DeliveryArea> update(@PathVariable Long id, @RequestBody DeliveryArea area) {
        return Result.success(deliveryAreaService.update(id, area));
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        deliveryAreaService.delete(id);
        return Result.success();
    }
}
