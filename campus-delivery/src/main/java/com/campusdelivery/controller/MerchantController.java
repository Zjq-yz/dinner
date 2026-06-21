package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.entity.*;
import com.campusdelivery.service.MerchantService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/merchant")
public class MerchantController {

    private final MerchantService merchantService;

    public MerchantController(MerchantService merchantService) { this.merchantService = merchantService; }

    // ========== 商家 ==========
    @GetMapping
    public Result<?> list(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "10") int size) {
        return Result.success(merchantService.list(PageRequest.of(page, size)));
    }

    @GetMapping("/open")
    public Result<List<Merchant>> listOpen() {
        return Result.success(merchantService.listOpen());
    }

    @GetMapping("/search")
    public Result<?> search(@RequestParam String keyword,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size) {
        return Result.success(merchantService.search(keyword, PageRequest.of(page, size)));
    }

    @GetMapping("/{id}")
    public Result<Merchant> getById(@PathVariable Long id) {
        return Result.success(merchantService.getById(id));
    }

    @PostMapping
    public Result<Merchant> add(@RequestBody Merchant merchant) {
        return Result.success(merchantService.add(merchant));
    }

    @PutMapping("/{id}")
    public Result<Merchant> update(@PathVariable Long id, @RequestBody Merchant merchant) {
        return Result.success(merchantService.update(id, merchant));
    }

    @GetMapping("/{id}/stats")
    public Result<Map<String, Object>> stats(@PathVariable Long id) {
        return Result.success(merchantService.getMerchantStats(id));
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        merchantService.delete(id);
        return Result.success();
    }

    // ========== 分类 ==========
    @GetMapping("/{merchantId}/categories")
    public Result<List<Category>> categories(@PathVariable Long merchantId) {
        return Result.success(merchantService.listCategories(merchantId));
    }

    @PostMapping("/category")
    public Result<Category> addCategory(@RequestBody Category category) {
        return Result.success(merchantService.addCategory(category));
    }

    @PutMapping("/category/{id}")
    public Result<Category> updateCategory(@PathVariable Long id, @RequestBody Category category) {
        return Result.success(merchantService.updateCategory(id, category));
    }

    @DeleteMapping("/category/{id}")
    public Result<?> deleteCategory(@PathVariable Long id) {
        merchantService.deleteCategory(id);
        return Result.success();
    }

    // ========== 菜品 ==========
    @GetMapping("/{merchantId}/dishes")
    public Result<?> dishes(@PathVariable Long merchantId,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size) {
        return Result.success(merchantService.listDishes(merchantId, PageRequest.of(page, size)));
    }

    @GetMapping("/dishes/search")
    public Result<?> searchDishes(@RequestParam String keyword,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size) {
        return Result.success(merchantService.searchDishes(keyword, PageRequest.of(page, size)));
    }

    @GetMapping("/dish/{id}")
    public Result<Dish> getDish(@PathVariable Long id) {
        return Result.success(merchantService.getDishById(id));
    }

    @PostMapping("/dish")
    public Result<Dish> addDish(@RequestBody Dish dish) {
        return Result.success(merchantService.addDish(dish));
    }

    @PutMapping("/dish/{id}")
    public Result<Dish> updateDish(@PathVariable Long id, @RequestBody Dish dish) {
        return Result.success(merchantService.updateDish(id, dish));
    }

    @DeleteMapping("/dish/{id}")
    public Result<?> deleteDish(@PathVariable Long id) {
        merchantService.deleteDish(id);
        return Result.success();
    }
}
