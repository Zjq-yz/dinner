package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.entity.*;
import com.campusdelivery.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MerchantService {

    private final MerchantRepository merchantRepository;
    private final CategoryRepository categoryRepository;
    private final DishRepository dishRepository;
    private final OrderInfoRepository orderInfoRepository;
    private final ReviewRepository reviewRepository;
    private final OrderService orderService;

    public MerchantService(MerchantRepository merchantRepository, CategoryRepository categoryRepository,
                           DishRepository dishRepository, OrderInfoRepository orderInfoRepository,
                           ReviewRepository reviewRepository, OrderService orderService) {
        this.merchantRepository = merchantRepository;
        this.categoryRepository = categoryRepository;
        this.dishRepository = dishRepository;
        this.orderInfoRepository = orderInfoRepository;
        this.reviewRepository = reviewRepository;
        this.orderService = orderService;
    }

    // ========== 商家管理 ==========
    public Page<Merchant> list(Pageable pageable) {
        return merchantRepository.findAll(pageable);
    }

    public Page<Merchant> search(String keyword, Pageable pageable) {
        return merchantRepository.findByNameContaining(keyword, pageable);
    }

    public List<Merchant> listOpen() {
        return merchantRepository.findByStatus(1);
    }

    public Merchant getById(Long id) {
        return merchantRepository.findById(id)
                .orElseThrow(() -> new BusinessException("商家不存在"));
    }

    public Merchant add(Merchant merchant) {
        return merchantRepository.save(merchant);
    }

    public Merchant update(Long id, Merchant data) {
        Merchant m = getById(id);
        if (data.getName() != null) m.setName(data.getName());
        if (data.getLogo() != null) m.setLogo(data.getLogo());
        if (data.getPhone() != null) m.setPhone(data.getPhone());
        if (data.getDescription() != null) m.setDescription(data.getDescription());
        if (data.getOpeningTime() != null) m.setOpeningTime(data.getOpeningTime());
        if (data.getClosingTime() != null) m.setClosingTime(data.getClosingTime());
        if (data.getMinDelivery() != null) m.setMinDelivery(data.getMinDelivery());
        if (data.getDeliveryFee() != null) m.setDeliveryFee(data.getDeliveryFee());
        if (data.getStatus() != null) m.setStatus(data.getStatus());
        return merchantRepository.save(m);
    }

    @Transactional
    public void delete(Long id) {
        Merchant m = getById(id);
        dishRepository.deleteByMerchantId(id);
        categoryRepository.deleteByMerchantId(id);
        merchantRepository.delete(m);
    }

    // ========== 分类管理 ==========
    public List<Category> listCategories(Long merchantId) {
        return categoryRepository.findByMerchantIdOrderBySortOrderAsc(merchantId);
    }

    public Category addCategory(Category category) {
        return categoryRepository.save(category);
    }

    public Category updateCategory(Long id, Category data) {
        Category c = getCategoryById(id);
        if (data.getName() != null) c.setName(data.getName());
        if (data.getSortOrder() != null) c.setSortOrder(data.getSortOrder());
        return categoryRepository.save(c);
    }

    public void deleteCategory(Long id) {
        categoryRepository.deleteById(id);
    }

    private Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException("分类不存在"));
    }

    // ========== 菜品管理 ==========
    public Page<Dish> listDishes(Long merchantId, Pageable pageable) {
        return dishRepository.findByMerchantIdAndStatus(merchantId, 1, pageable);
    }

    public List<Dish> listDishesByCategory(Long categoryId) {
        return dishRepository.findByCategoryIdAndStatus(categoryId, 1);
    }

    public Dish getDishById(Long id) {
        return dishRepository.findById(id)
                .orElseThrow(() -> new BusinessException("菜品不存在"));
    }

    public Page<Dish> searchDishes(String keyword, Pageable pageable) {
        return dishRepository.findByNameContainingAndStatus(keyword, 1, pageable);
    }

    public Dish addDish(Dish dish) {
        return dishRepository.save(dish);
    }

    public Dish updateDish(Long id, Dish data) {
        Dish d = getDishById(id);
        if (data.getName() != null) d.setName(data.getName());
        if (data.getCategoryId() != null) d.setCategoryId(data.getCategoryId());
        if (data.getImage() != null) d.setImage(data.getImage());
        if (data.getDescription() != null) d.setDescription(data.getDescription());
        if (data.getPrice() != null) d.setPrice(data.getPrice());
        if (data.getStock() != null) d.setStock(data.getStock());
        if (data.getStatus() != null) d.setStatus(data.getStatus());
        return dishRepository.save(d);
    }

    public void deleteDish(Long id) {
        Dish d = getDishById(id);
        dishRepository.delete(d);
    }

    // ========== 商家后台数据 ==========
    public Map<String, Object> getMerchantStats(Long merchantId) {
        Map<String, Object> stats = new HashMap<>();
        long dishCount = dishRepository.findByMerchantIdAndStatus(merchantId, 1).size();
        long pendingOrders = orderInfoRepository.findByMerchantIdOrderByCreateTimeDesc(merchantId, Pageable.unpaged())
                .stream().filter(o -> "PAID".equals(o.getStatus()) || "PREPARING".equals(o.getStatus())).count();
        stats.put("dishCount", dishCount);
        stats.put("pendingOrders", pendingOrders);
        stats.put("totalOrders", orderInfoRepository.findByMerchantIdOrderByCreateTimeDesc(merchantId, Pageable.unpaged()).getTotalElements());
        return stats;
    }
}
